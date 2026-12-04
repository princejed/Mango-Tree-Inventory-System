package hardwareStore;

public class ItemDisplayFormatter {

    public static void printItemDetails(Item item) {
        System.out.println("--------------------------------------------------");
        System.out.println("Item ID: " + item.getId());
        System.out.println("Item Name: " + item.getName());
        System.out.println("Category: " + item.getCategory());
        System.out.println("Unit: " + item.getUnitName());

        if (item.getTotalStock() % 1 == 0) {
            System.out.printf("Quantity: %.0f\n", item.getTotalStock());
            System.out.printf("Reorder Level: %.0f\n", item.getReorderLevel());
        } else {
            System.out.printf("Quantity: %.2f\n", item.getTotalStock());
            System.out.printf("Reorder Level: %.2f\n", item.getReorderLevel());
        }

        System.out.printf("Unit Price: PHP %.2f\n", item.getPricePerUnit());
        System.out.printf("Total Stock Value: PHP %.2f\n", item.getTotalStockValue());
        System.out.println("--------------------------------------------------");
    }
}
