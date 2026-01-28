import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DataRetriever {
    Dish findDishById(Integer id) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                            select dish.id as dish_id, dish.name as dish_name, dish_type, dish.price as dish_price, dish.selling_price as dish_selling_price
                            from dish
                            where dish.id = ?;
                            """);
            preparedStatement.setInt(1, id);
            ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                Dish dish = new Dish();
                dish.setId(resultSet.getInt("dish_id"));
                dish.setName(resultSet.getString("dish_name"));
                dish.setDishType(DishTypeEnum.valueOf(resultSet.getString("dish_type")));
                dish.setPrice(resultSet.getObject("dish_price") == null
                        ? null : resultSet.getDouble("dish_price"));
                Object sellingPrice = resultSet.getObject("dish_selling_price");
                dish.setSellingPrice(sellingPrice == null ? null : resultSet.getDouble("dish_selling_price"));
                dish.setIngredients(findIngredientByDishId(id));
                return dish;
            }
            dbConnection.closeConnection(connection);
            throw new RuntimeException("Dish not found " + id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    Dish saveDish(Dish toSave) {
        String upsertDishSql = """
                    INSERT INTO dish (id, price, name, dish_type)
                    VALUES (?, ?, ?, ?::dish_type)
                    ON CONFLICT (id) DO UPDATE
                    SET name = EXCLUDED.name,
                        dish_type = EXCLUDED.dish_type
                    RETURNING id
                """;

        try (Connection conn = new DBConnection().getConnection()) {
            conn.setAutoCommit(false);
            Integer dishId;
            try (PreparedStatement ps = conn.prepareStatement(upsertDishSql)) {
                if (toSave.getId() != null) {
                    ps.setInt(1, toSave.getId());
                } else {
                    ps.setInt(1, getNextSerialValue(conn, "dish", "id"));
                }
                if (toSave.getPrice() != null) {
                    ps.setDouble(2, toSave.getPrice());
                } else {
                    ps.setNull(2, Types.DOUBLE);
                }
                ps.setString(3, toSave.getName());
                ps.setString(4, toSave.getDishType().name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    dishId = rs.getInt(1);
                }
            }

            List<Ingredient> newIngredients = toSave.getIngredients();
            detachIngredients(conn, dishId, newIngredients);
            attachIngredients(conn, dishId, newIngredients);

            conn.commit();
            return findDishById(dishId);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Ingredient> createIngredients(List<Ingredient> newIngredients) {
        if (newIngredients == null || newIngredients.isEmpty()) {
            return List.of();
        }
        List<Ingredient> savedIngredients = new ArrayList<>();
        DBConnection dbConnection = new DBConnection();
        Connection conn = dbConnection.getConnection();
        try {
            conn.setAutoCommit(false);
            String insertSql = """
                        INSERT INTO ingredient (id, name, category, price, required_quantity)
                        VALUES (?, ?, ?::ingredient_category, ?, ?)
                        RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                for (Ingredient ingredient : newIngredients) {
                    if (ingredient.getId() != null) {
                        ps.setInt(1, ingredient.getId());
                    } else {
                        ps.setInt(1, getNextSerialValue(conn, "ingredient", "id"));
                    }
                    ps.setString(2, ingredient.getName());
                    ps.setString(3, ingredient.getCategory().name());
                    ps.setDouble(4, ingredient.getPrice());
                    if (ingredient.getQuantity() != null) {
                        ps.setDouble(5, ingredient.getQuantity());
                    }else {
                        ps.setNull(5, Types.DOUBLE);
                    }

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        int generatedId = rs.getInt(1);
                        ingredient.setId(generatedId);
                        savedIngredients.add(ingredient);
                    }
                }
                conn.commit();
                return savedIngredients;
            } catch (SQLException e) {
                conn.rollback();
                throw new RuntimeException(e);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            dbConnection.closeConnection(conn);
        }
    }


    private void detachIngredients(Connection conn, Integer dishId, List<Ingredient> ingredients)
            throws SQLException {

        // NOUVEAU : Supprimer de dish_ingredient au lieu de mettre id_dish à NULL
        String deleteSql = "DELETE FROM dish_ingredient WHERE id_dish = ?";

        if (ingredients == null || ingredients.isEmpty()) {
            // Supprimer TOUTES les relations de ce plat
            try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                ps.setInt(1, dishId);
                ps.executeUpdate();
            }
            return;
        }

        // Supprimer seulement les relations qui ne sont PAS dans la nouvelle liste
        String baseSql = """
                DELETE FROM dish_ingredient 
                WHERE id_dish = ? AND id_ingredient NOT IN (%s)
                """;

        String inClause = ingredients.stream()
                .map(i -> "?")
                .collect(Collectors.joining(","));

        String sql = String.format(baseSql, inClause);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, dishId);
            int index = 2;
            for (Ingredient ingredient : ingredients) {
                ps.setInt(index++, ingredient.getId());
            }
            ps.executeUpdate();
        }
    }

    private void attachIngredients(Connection conn, Integer dishId, List<Ingredient> ingredients)
            throws SQLException {

        if (ingredients == null || ingredients.isEmpty()) {
            return;
        }

        // NOUVEAU : Insérer ou mettre à jour dans dish_ingredient
        String upsertSql = """
                INSERT INTO dish_ingredient (id_dish, id_ingredient, quantity_required, unit)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (id_dish, id_ingredient) 
                DO UPDATE SET 
                    quantity_required = EXCLUDED.quantity_required,
                    unit = EXCLUDED.unit
                """;

        try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
            for (Ingredient ingredient : ingredients) {
                ps.setInt(1, dishId);
                ps.setInt(2, ingredient.getId());

                // Utilise la quantité de l'ingrédient, ou 0.0 si null
                Double quantite = ingredient.getQuantity();
                ps.setDouble(3, quantite != null ? quantite : 0.0);

                // Pour l'instant, on met "KG" par défaut
                ps.setString(4, "KG");

                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<Ingredient> findIngredientByDishId(Integer idDish) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        List<Ingredient> ingredients = new ArrayList<>();
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                    SELECT i.id, i.name, i.price, i.category, di.quantity_required
                    FROM ingredient i
                    JOIN dish_ingredient di ON i.id = di.id_ingredient
                    WHERE di.id_dish = ?;
                    """);
            preparedStatement.setInt(1, idDish);
            ResultSet resultSet = preparedStatement.executeQuery();
            Ingredient ingredient = null;
            while (resultSet.next()) {
                ingredient = new Ingredient();
                ingredient.setId(resultSet.getInt("id"));
                ingredient.setName(resultSet.getString("name"));
                ingredient.setPrice(resultSet.getDouble("price"));
                ingredient.setCategory(CategoryEnum.valueOf(resultSet.getString("category")));
                Object requiredQuantity = resultSet.getObject("quantity_required");
                ingredient.setQuantity(requiredQuantity == null ? null : resultSet.getDouble("quantity_required"));
                ingredients.add(ingredient);
            }
            List<StockMovement> movements = findStockMovementsByIngredientId(ingredient.getId());
            ingredient.setStockMovementList(movements);
            dbConnection.closeConnection(connection);
            return ingredients;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    private String getSerialSequenceName(Connection conn, String tableName, String columnName)
            throws SQLException {

        String sql = "SELECT pg_get_serial_sequence(?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return null;
    }

    private int getNextSerialValue(Connection conn, String tableName, String columnName)
            throws SQLException {

        String sequenceName = getSerialSequenceName(conn, tableName, columnName);
        if (sequenceName == null) {
            throw new IllegalArgumentException(
                    "Any sequence found for " + tableName + "." + columnName
            );
        }

        // Supprime l'appel à updateSequenceNextValue
        // updateSequenceNextValue(conn, tableName, columnName, sequenceName);

        String nextValSql = "SELECT nextval(?)";

        try (PreparedStatement ps = conn.prepareStatement(nextValSql)) {
            ps.setString(1, sequenceName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private void updateSequenceNextValue(Connection conn, String tableName, String columnName, String sequenceName) throws SQLException {
        String setValSql = String.format(
                "SELECT setval('%s', (SELECT COALESCE(MAX(%s), 0) FROM %s))",
                sequenceName, columnName, tableName
        );

        try (PreparedStatement ps = conn.prepareStatement(setValSql)) {
            ps.executeQuery();
        }
    }



    public List<StockMovement> findStockMovementsByIngredientId(Integer ingredientId) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        List<StockMovement> movements = new ArrayList<>();

        try {
            PreparedStatement ps = connection.prepareStatement(
                    "SELECT id, id_ingredient, quantity, unit, movement_date " +
                    "FROM stock_movement WHERE id_ingredient = ? " +
                    "ORDER BY movement_date");
            ps.setInt(1, ingredientId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                StockMovement movement = new StockMovement();
                movement.setId(rs.getInt("id"));
                movement.setIngredientId(rs.getInt("id_ingredient"));
                movement.setQuantity(rs.getDouble("quantity"));
                movement.setUnit(rs.getString("unit"));
                movement.setMovementDate(rs.getTimestamp("movement_date").toLocalDateTime());
                movements.add(movement);
            }

            dbConnection.closeConnection(connection);
            return movements;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    public Ingredient saveIngredient(Ingredient toSave) {
        // 1. Sauvegarder l'ingrédient lui-même
        String upsertIngredientSql = """
            INSERT INTO ingredient (id, name, category, price)
            VALUES (?, ?, ?::ingredient_category, ?)
            ON CONFLICT (id) DO UPDATE
            SET name = EXCLUDED.name,
                category = EXCLUDED.category,
                price = EXCLUDED.price
            RETURNING id
            """;

        try (Connection conn = new DBConnection().getConnection()) {
            conn.setAutoCommit(false);
            Integer ingredientId;

            try (PreparedStatement ps = conn.prepareStatement(upsertIngredientSql)) {
                if (toSave.getId() != null) {
                    ps.setInt(1, toSave.getId());
                } else {
                    ps.setInt(1, getNextSerialValue(conn, "ingredient", "id"));
                }

                ps.setString(2, toSave.getName());
                ps.setString(3, toSave.getCategory().name());
                ps.setDouble(4, toSave.getPrice());

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    ingredientId = rs.getInt(1);
                    toSave.setId(ingredientId);
                }
            }

            // 2. Sauvegarder les mouvements de stock (question 2b)
            saveStockMovements(conn, ingredientId, toSave.getStockMovementList());

            conn.commit();
            return findIngredientById(ingredientId); // À créer cette méthode

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Méthode auxiliaire pour sauvegarder les mouvements
    private void saveStockMovements(Connection conn, Integer ingredientId,
                                    List<StockMovement> movements) throws SQLException {
        if (movements == null || movements.isEmpty()) {
            return;
        }

        // Requête pour les NOUVEAUX mouvements (id = null)
        String insertNewMovementSql = """
            INSERT INTO stock_movement (id_ingredient, quantity, unit, movement_date)
            VALUES (?, ?, ?, ?)
            """;

        // Requête pour les mouvements EXISTANTS (on ne fait rien selon l'énoncé)
        // Mais on doit quand même les ignorer proprement

        try (PreparedStatement ps = conn.prepareStatement(insertNewMovementSql, Statement.RETURN_GENERATED_KEYS)) {
            int newCount = 0;
            for (StockMovement movement : movements) {
                if (movement.getId() == null) {
                    // Seulement les NOUVEAUX mouvements
                    ps.setInt(1, ingredientId);
                    ps.setDouble(2, movement.getQuantity());
                    ps.setString(3, movement.getUnit() != null ? movement.getUnit() : "KG");

                    if (movement.getMovementDate() != null) {
                        ps.setTimestamp(4, Timestamp.valueOf(movement.getMovementDate()));
                    } else {
                        ps.setTimestamp(4, new Timestamp(System.currentTimeMillis()));
                    }

                    ps.addBatch();
                    newCount++;
                }
            }

            if (newCount > 0) {
                ps.executeBatch();
                System.out.println(newCount + " nouveau(x) mouvement(s) de stock ajouté(s)");
            }
        }
    }

    // Méthode pour trouver un ingrédient par son ID (à créer)
    public Ingredient findIngredientById(Integer id) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();

        try {
            PreparedStatement ps = connection.prepareStatement(
                    "SELECT id, name, category, price FROM ingredient WHERE id = ?");
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Ingredient ingredient = new Ingredient();
                ingredient.setId(rs.getInt("id"));
                ingredient.setName(rs.getString("name"));
                ingredient.setCategory(CategoryEnum.valueOf(rs.getString("category")));
                ingredient.setPrice(rs.getDouble("price"));

                // Charger les mouvements de stock
                List<StockMovement> movements = findStockMovementsByIngredientId(id);
                ingredient.setStockMovementList(movements);

                return ingredient;
            }

            dbConnection.closeConnection(connection);
            throw new RuntimeException("Ingredient not found " + id);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }



    // Méthode pour calculer le stock actuel d'un ingrédient
    public Double getCurrentStock(Integer ingredientId) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();

        try {
            PreparedStatement ps = connection.prepareStatement(
                    "SELECT SUM(quantity) as total_stock " +
                    "FROM stock_movement " +
                    "WHERE id_ingredient = ?");
            ps.setInt(1, ingredientId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Double total = rs.getDouble("total_stock");
                return rs.wasNull() ? 0.0 : total;
            }

            dbConnection.closeConnection(connection);
            return 0.0;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Méthode pour voir tous les stocks
    public Map<Integer, Double> getAllStocks() {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        Map<Integer, Double> stocks = new HashMap<>();

        try {
            PreparedStatement ps = connection.prepareStatement(
                    "SELECT i.id, i.name, COALESCE(SUM(sm.quantity), 0) as stock " +
                    "FROM ingredient i " +
                    "LEFT JOIN stock_movement sm ON i.id = sm.id_ingredient " +
                    "GROUP BY i.id, i.name " +
                    "ORDER BY i.id");
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                stocks.put(rs.getInt("id"), rs.getDouble("stock"));
                System.out.println("   - " + rs.getString("name") +
                                   " (ID:" + rs.getInt("id") +
                                   ") : " + rs.getDouble("stock") + " KG");
            }

            dbConnection.closeConnection(connection);
            return stocks;

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
