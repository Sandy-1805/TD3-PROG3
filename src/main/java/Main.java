import java.util.List;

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
    }

    // Log after changes
//        dish.setIngredients(List.of(new Ingredient(1), new Ingredient(2)));
//        Dish newDish = dataRetriever.saveDish(dish);
//        System.out.println(newDish);

    // Ingredient creations
    //List<Ingredient> createdIngredients = dataRetriever.createIngredients(List.of(new Ingredient(null, "Fromage", CategoryEnum.DAIRY, 1200.0)));
    //System.out.println(createdIngredients);
}
