import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        // Log before changes
        DataRetriever dataRetriever = new DataRetriever();
        Dish dish = dataRetriever.findDishById(4);
        System.out.println("=== Plat ===");
        System.out.println(dish);
        System.out.println("\n=== Coût du plat ===");
        System.out.println("Coût: " + dish.getDishCost() + " Ar");

        System.out.println("------------------------------------------");
        Dish dish1 = dataRetriever.findDishById(1);
        System.out.println(dish1);// Salade fraîche
        System.out.println("\n=== Plat 1 (Salade fraîche) ===");
        System.out.println("Coût: " + dish1.getDishCost() + " Ar");


        System.out.println("=== TEST DES CALCULS ===\n");
        // Test pour chaque plat
        for (int i = 1; i <= 5; i++) {
            try {
                Dish dish2 = dataRetriever.findDishById(i);
                System.out.println("Plat #" + i + ": " + dish2.getName());
                System.out.println("  Type: " + dish2.getDishType());
                System.out.println("  Prix de vente: " +
                                   (dish2.getSellingPrice() == null ? "NULL" : dish2.getSellingPrice() + " Ar"));
                System.out.println("  Coût: " + dish2.getDishCost() + " Ar");

                try {
                    System.out.println("  Marge brute: " + dish2.getGrossMargin() + " Ar");
                } catch (RuntimeException e) {
                    System.out.println("  Marge brute: ERREUR - " + e.getMessage());
                }
                System.out.println();

            } catch (Exception e) {
                System.out.println("Erreur pour le plat #" + i + ": " + e.getMessage());
            }
        }


        try {
            // 1. Récupérer un plat existant
            Dish plat = dataRetriever.findDishById(1); // Salade fraîche
            System.out.println("1. Plat récupéré : " + plat.getName());
            System.out.println("   Ingrédients actuels : " + plat.getIngredients().size());
        } catch (Exception e) {
            System.out.println("\nERREUR : " + e.getMessage());
            System.out.println("id_dish n'existe plus.");
            e.printStackTrace();
        }


        System.out.println("=== TEST de saveDish() APRÈS modification ===\n");

        try {
            // 1. Récupérer un plat
            Dish plat = dataRetriever.findDishById(1); // Salade fraîche
            System.out.println("1. Plat récupéré : " + plat.getName());
            System.out.println("   Coût actuel : " + plat.getDishCost() + " Ar");

            // 2. Modifier la quantité d'un ingrédient
            List<Ingredient> ingredients = plat.getIngredients();
            if (!ingredients.isEmpty()) {
                // Augmenter la quantité de tomates
                for (Ingredient ing : ingredients) {
                    if (ing.getName().equals("Tomate")) {
                        System.out.println("\n2. Modification de la quantité de " + ing.getName());
                        System.out.println("   Ancienne quantité : " + ing.getQuantity() + " KG");
                        ing.setQuantity(0.25);
                        System.out.println("   Nouvelle quantité : " + ing.getQuantity() + " KG");
                        break;
                    }
                }
            }

            // 3. Sauvegarder
            System.out.println("\n3. Sauvegarde en cours...");
            Dish platModifie = dataRetriever.saveDish(plat);

            // 4. Vérifier
            System.out.println("\n4. Vérification :");
            System.out.println("   Nom : " + platModifie.getName());
            System.out.println("   Nouveau coût : " + platModifie.getDishCost() + " Ar");


            // 5. Vérifier en re-chargeant depuis la base
            System.out.println("\n5. Re-chargement depuis la base :");
            Dish platRecharge = dataRetriever.findDishById(1);
            System.out.println("   Coût après re-chargement : " + platRecharge.getDishCost() + " Ar");

        } catch (Exception e) {
            System.out.println("\nERREUR : " + e.getMessage());
            e.printStackTrace();
        }




        System.out.println("=== TD4 : SYSTÈME COMPLET DE GESTION DES STOCKS ===\n");

        // 1. Afficher tous les stocks actuels
        System.out.println("1. ÉTAT DES STOCKS INITIAUX :");
        dataRetriever.getAllStocks();

        // 2. Simuler une vente de plat (diminue les stocks)
        System.out.println("\n2. SIMULATION : Vente d'un 'Gâteau au chocolat' (ID:4)");
        System.out.println("   Ingrédients nécessaires :");

        Dish gateau = dataRetriever.findDishById(4);
        for (Ingredient ing : gateau.getIngredients()) {
            Double stockActuel = dataRetriever.getCurrentStock(ing.getId());
            Double quantiteNecessaire = ing.getQuantity();

            System.out.println("   - " + ing.getName() +
                               " : besoin de " + quantiteNecessaire + " KG" +
                               ", stock actuel : " + stockActuel + " KG");

            if (stockActuel >= quantiteNecessaire) {
                // Ajouter un mouvement négatif (utilisation)
                StockMovement utilisation = new StockMovement();
                utilisation.setIngredientId(ing.getId());
                utilisation.setQuantity(-quantiteNecessaire);
                utilisation.setUnit("KG");
                utilisation.setMovementDate(LocalDateTime.now());

                // Charger l'ingrédient, ajouter le mouvement, sauvegarder
                Ingredient ingredientMaj = dataRetriever.findIngredientById(ing.getId());
                ingredientMaj.getStockMovementList().add(utilisation);
                dataRetriever.saveIngredient(ingredientMaj);

                System.out.println("     ✓ Stock diminué de " + quantiteNecessaire + " KG");
            } else {
                System.out.println("     ✗ STOCK INSUFFISANT ! Commande nécessaire.");
            }
        }

        // 3. Simuler un réapprovisionnement
        System.out.println("\n3. SIMULATION : Réapprovisionnement de Tomate");
        Ingredient tomate = dataRetriever.findIngredientById(2);

        Double quantiteAchetee = 10.0;

        StockMovement reappro = new StockMovement();
        reappro.setIngredientId(tomate.getId());
        reappro.setQuantity(quantiteAchetee);
        reappro.setUnit("KG");
        reappro.setMovementDate(LocalDateTime.now());

        tomate.getStockMovementList().add(reappro);
        dataRetriever.saveIngredient(tomate);
        System.out.println("   ✓ " + quantiteAchetee + " KG de tomates ajoutés au stock");


        // 4. Vérifier les stocks finaux
        System.out.println("\n4. ÉTAT DES STOCKS FINAUX :");
        dataRetriever.getAllStocks();

        // 5. Tester qu'on ne peut pas modifier un mouvement existant
        System.out.println("\n5. TEST : Immuabilité des mouvements");
        System.out.println("   Tentative de modification d'un mouvement existant...");

        // Prendre le premier mouvement de tomate
        Ingredient tomateAvecMouvements = dataRetriever.findIngredientById(2);
        if (!tomateAvecMouvements.getStockMovementList().isEmpty()) {
            StockMovement premierMouvement = tomateAvecMouvements.getStockMovementList().get(0);
            Double ancienneQuantite = premierMouvement.getQuantity();

            // Essayer de modifier la quantité
            premierMouvement.setQuantity(999.0); // Modification tentée

            // Sauvegarder (devrait ignorer ce mouvement car il a un ID)
            dataRetriever.saveIngredient(tomateAvecMouvements);

            // Recharger pour vérifier
            Ingredient tomateVerif = dataRetriever.findIngredientById(2);
            Double nouvelleQuantite = tomateVerif.getStockMovementList().get(0).getQuantity();

            if (Math.abs(nouvelleQuantite - ancienneQuantite) < 0.001) {
                System.out.println("     SUCCÈS : Le mouvement n'a pas été modifié (immuable)");
                System.out.println("     Ancienne quantité : " + ancienneQuantite);
                System.out.println("     Nouvelle quantité : " + nouvelleQuantite);
            } else {
                System.out.println("     ÉCHEC : Le mouvement a été modifié (bug)");
            }
        }

        // 6. Calculer la valeur du stock total
        System.out.println("\n6. VALEUR TOTALE DU STOCK :");
        Double valeurTotale = 0.0;
        Map<Integer, Double> stocks = dataRetriever.getAllStocks();

        for (Map.Entry<Integer, Double> entry : stocks.entrySet()) {
            Integer ingredientId = entry.getKey();
            Double quantite = entry.getValue();

            // Trouver le prix de l'ingrédient
            try {
                Ingredient ing = dataRetriever.findIngredientById(ingredientId);
                Double prix = ing.getPrice();
                Double valeur = quantite * prix;
                valeurTotale += valeur;

                System.out.println("   - " + ing.getName() +
                                   " : " + quantite + " KG × " + prix +
                                   " Ar/KG = " + valeur + " Ar");
            } catch (Exception e) {
                // Ignorer
            }
        }
        System.out.println("   TOTAL : " + valeurTotale + " Ar");

        System.out.println("\n=== FIN DU SYSTÈME DE GESTION DES STOCKS ===");
    }
}

    // Log after changes
//        dish.setIngredients(List.of(new Ingredient(1), new Ingredient(2)));
//        Dish newDish = dataRetriever.saveDish(dish);
//        System.out.println(newDish);

    // Ingredient creations
    //List<Ingredient> createdIngredients = dataRetriever.createIngredients(List.of(new Ingredient(null, "Fromage", CategoryEnum.DAIRY, 1200.0)));
    //System.out.println(createdIngredients);

