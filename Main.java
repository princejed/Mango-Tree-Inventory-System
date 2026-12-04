package hardwareStore;

import java.util.List;
import java.util.Scanner;

public class Main {
    private static int receiptCounter = 1;

    public static final String[] CATEGORIES = {
            "Construction Materials",
            "Plumbing Supplies",
            "Electrical Supplies",
            "Paint & Painting Supplies",
            "Hand Tools",
            "Power Tools",
            "Fixings",
            "Safety Equipment"
    };

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        InputValidator input = new InputValidator(scanner);
        InventoryManager manager;
        try {
            manager = new InventoryManager();
            receiptCounter = manager.getNextReceiptNumber();
        } catch (IllegalStateException e) {
            System.out.println("Storage error: " + e.getMessage());
            scanner.close();
            return;
        }

        System.out.println("=========================================================================");
        System.out.println("            MANGO TREE HARDWARE STORE - INVENTORY & POS                  ");
        System.out.println("=========================================================================");

        manager.checkLowStock();

        boolean running = true;
        while (running) {
            System.out.println("-------------------------------------------------------------------------");
            System.out.println("MAIN MENU:");
            System.out.println(" [1] Checkout");
            System.out.println(" [2] Display Inventory Catalog");
            System.out.println(" [3] Search Inventory");
            System.out.println(" [4] Add New Product");
            System.out.println(" [5] Restock Product");
            System.out.println(" [6] Remove Out-of-stock Product");
            System.out.println(" [7] View Low-stock Report");
            System.out.println(" [8] View Retail Stock Value");
            System.out.println(
                    " [9] Update Item Details\n [10] View Inventory Activity\n [11] Close Store & Exit Session");
            System.out.println("-------------------------------------------------------------------------");

            int choice = input.readInt("Select option (1-11): ", 1, 11);

            try {
                switch (choice) {
                    case 1:
                        handleCheckout(manager, input);
                        break;
                    case 2:
                        handleDisplayCatalog(manager, input);
                        break;
                    case 3:
                        handleSearch(manager, input);
                        break;
                    case 4:
                        handleAddItem(manager, input);
                        break;
                    case 5:
                        handleRestock(manager, input);
                        break;
                    case 6:
                        handleDelete(manager, input);
                        break;
                    case 7:
                        manager.checkLowStock();
                        break;
                    case 8:
                        manager.printTotalInventoryStockValue();
                        break;
                    case 9:
                        handleUpdate(manager, input);
                        break;
                    case 10:
                        manager.printHistory();
                        break;
                    case 11:
                        running = false;
                        manager.printDailyRevenueReportOnClose();
                        break;
                }
            } catch (IllegalStateException e) {
                System.out.println("Storage error: " + e.getMessage() + " Restart after fixing the file problem.");
                running = false;
            }
        }
        scanner.close();
    }

    private static void handleCheckout(InventoryManager manager, InputValidator input) {
        System.out.println("\n========================================");
        System.out.println("      MANGO TREE HARDWARE STORE");
        System.out.println("             SALES MODULE");
        System.out.println("========================================\n");

        List<Item> catalog = manager.getCatalog();
        if (catalog.isEmpty()) {
            System.out.println("No products available in inventory.");
            return;
        }

        System.out.println("Available Products:\n");
        for (Item item : catalog) {
            System.out.printf("[%s] %-25s - PHP %.2f / %s\n",
                    item.getId(), item.getName(), item.getPricePerUnit(), item.getUnitName());
        }

        System.out.println("\n========================================");
        System.out.println("               NEW SALE");
        System.out.println("========================================\n");

        String txId = "TX-" + String.format("%04d", receiptCounter);
        Transaction tx = new Transaction(txId);

        boolean adding = true;
        while (adding) {
            Item item = input.readExistingItem("Enter Item ID", manager);
            if (item == null)
                break;
            double available = item.getTotalStock() - tx.getQuantityInCart(item);
            if (available < 0.000000001) {
                System.out.println("[Error] No more stock available for this item. Choose another ID.");
                continue;
            }
            System.out.println("Item Name: " + item.getName());
            System.out.printf("Available to add: %.2f %s%n", available, item.getUnitName());
            double qty;
            while (true) {
                qty = input.readQuantity("Enter quantity (0 to choose another item): ", item, true);
                if (qty - available <= 0.000000001)
                    break;
                System.out.println("[Error] Quantity exceeds available stock. Try again.");
            }
            if (qty == 0)
                continue;
            tx.addLineItem(item, qty);
            System.out.println("Item added to cart!");

            System.out.println("\n----------------------------------------\n");
            String choice = input.readYN("Add another item? (Y/N): ");
            if (choice.equalsIgnoreCase("N")) {
                adding = false;
            } else {
                System.out.println();
            }
        }

        if (tx.getLineItems().isEmpty()) {
            System.out.println("Cart is empty. Transaction aborted.");
            return;
        }

        System.out.println("\nCart summary:");
        for (SaleLine line : tx.getLineItems())
            System.out.printf("%s | %.2f %s | PHP %.2f%n", line.getItem().getName(), line.getQuantitySold(),
                    line.getItem().getUnitName(), line.getSubtotal());
        System.out.printf("Total: PHP %.2f%n", tx.calculateTotal());
        if (!input.readYN("Confirm purchase? (Y/N): ").equals("Y")) {
            System.out.println("Sale cancelled. Stock unchanged.");
            return;
        }
        double payment = input.readMoney("Cash received: PHP ", tx.calculateTotal());
        try {
            manager.processTransaction(tx);
            String receiptNo = String.format("OR-%04d", receiptCounter++);
            String receipt = ReceiptPrinter.generateReceipt(tx, receiptNo);
            System.out.println(receipt);
            System.out.printf("Cash: PHP %.2f | Change: PHP %.2f%n", payment, payment - tx.calculateTotal());
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            System.out.println("Transaction Error: " + e.getMessage());
        }

        System.out.println();

    }

    private static void handleDisplayCatalog(InventoryManager manager, InputValidator input) {
        System.out.println("\n--- DISPLAY / SORT CATALOG ---");
        System.out.println("1: View Specific Category");
        System.out.println("2: Alphabetical (Name)");
        System.out.println("3: Price (Low to High)");
        System.out.println("4: Price (High to Low)");

        int sortChoice = input.readInt("Choose option (1-4): ", 1, 4);
        List<Item> displayList;

        if (sortChoice == 1) {
            System.out.println("\nWhich category would you like to view?");
            String chosenCategory = promptCategorySelection(input);
            displayList = manager.getItemsByCategory(chosenCategory);
            System.out.println("\nShowing items under category: " + chosenCategory);
        } else {
            InventoryManager.SortCriteria criteria = InventoryManager.SortCriteria.ALPHABETICAL;
            if (sortChoice == 3)
                criteria = InventoryManager.SortCriteria.PRICE_ASC;
            else if (sortChoice == 4)
                criteria = InventoryManager.SortCriteria.PRICE_DESC;
            System.out.println("\nBEFORE SORTING:");
            printSortPreview(manager.getCatalog());
            displayList = manager.getSortedCatalog(criteria);
            System.out.println("\nAFTER SORTING (name/price or price/name):");
        }

        if (displayList.isEmpty()) {
            System.out.println("No items found for this selection.");
            return;
        }

        System.out.println("\n==================================================");
        System.out.println("             CURRENT INVENTORY CATALOG            ");
        System.out.println("==================================================");

        double grandTotalValue = 0.0;
        for (Item item : displayList) {
            ItemDisplayFormatter.printItemDetails(item);
            grandTotalValue += item.getTotalStockValue();
        }

        System.out.printf("\n>>> TOTAL VALUE OF DISPLAYED STOCK: PHP %,.2f <<<\n", grandTotalValue);
    }

    private static void printSortPreview(List<Item> items) {
        for (Item item : items) {
            System.out.printf("%s | %-28s | PHP %.2f\n", item.getId(), item.getName(), item.getPricePerUnit());
        }
    }

    private static void handleUpdate(InventoryManager manager, InputValidator input) {
        try {
            Item item = input.readExistingItem("Enter Item ID to update", manager);
            if (item == null)
                return;
            String id = item.getId();
            ItemDisplayFormatter.printItemDetails(item);
            String name = input.readNonEmptyString("Enter new name: ");
            double price = input.readMoney("Enter new unit price: PHP ", 0.01);
            String category = promptCategorySelection(input);
            manager.updateItem(id, name, price, category);
            System.out.println("Item details updated.");
        } catch (ItemNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void handleSearch(InventoryManager manager, InputValidator input) {
        String query = input.readNonEmptyString("Enter search keyword (ID, Name, or Category): ");
        List<Item> results = manager.search(query);
        System.out.println("\nSearch Results (" + results.size() + " found):");
        for (Item i : results) {
            ItemDisplayFormatter.printItemDetails(i);
        }
    }

    private static void handleAddItem(InventoryManager manager, InputValidator input) {
        System.out.println("\n--- ADD NEW ITEM TO CATALOG ---");
        System.out.println("1: General Hardware (Piece, Bag, Sheet, Set, etc.)");
        System.out.println("2: Fixings (Kilogram)");
        System.out.println("3: Wire/Cable (Meter)");
        int typeChoice = input.readInt("Select item type (1-3): ", 1, 3);

        String id = manager.generateNextItemId();
        System.out.println("Generated Item ID: " + id);

        String name = input.readNonEmptyString("Enter Item Name: ");
        String category = promptCategorySelection(input);
        String unit;
        if (typeChoice == 2)
            unit = "Kilogram";
        else if (typeChoice == 3)
            unit = "Meter";
        else {
            String[] units = { "Piece", "Bag", "Sheet", "Set", "Length", "Can", "Gallon", "Box", "Cubic Meter",
                    "Liter" };
            for (int i = 0; i < units.length; i++)
                System.out.println((i + 1) + ": " + units[i]);
            unit = units[input.readInt("Select unit: ", 1, units.length) - 1];
        }
        double price = input.readMoney("Enter Unit Price: PHP ", 0.01);

        Item newItem;
        if (typeChoice == 1) {
            int threshold = input.readInt("Enter Reorder Threshold Level: ", 1, 500);
            newItem = new GeneralHardwareItem(id, name, price, category, unit, threshold);
        } else if (typeChoice == 2) {
            double size = input.readDouble("Enter Fixing Size in mm: ", 0.1);
            newItem = new FixingItem(id, name, price, category, unit, size);
        } else {
            int gauge = input.readInt("Enter Wire Gauge (AWG): ", 1, 40);
            newItem = new WireItem(id, name, price, category, unit, gauge);
        }

        double initialQty = input.readQuantity("Enter initial stock: ", newItem, true);
        if (initialQty > 0) {
            newItem.addStock(initialQty);
        }

        manager.createItem(newItem);
        System.out.println("\n Item [" + id + "] successfully saved to catalog and updated in inventory.txt!");
    }

    private static String promptCategorySelection(InputValidator input) {
        System.out.println("Select Category:");
        for (int i = 0; i < CATEGORIES.length; i++) {
            System.out.printf(" [%d] %s\n", (i + 1), CATEGORIES[i]);
        }
        int choice = input.readInt("Choose option (1-8): ", 1, CATEGORIES.length);
        return CATEGORIES[choice - 1];
    }

    private static void handleRestock(InventoryManager manager, InputValidator input) {
        System.out.println("\n--- RESTOCK ITEM ---");
        Item item = input.readExistingItem("Enter Item ID to restock", manager);
        if (item == null)
            return;
        try {
            String id = item.getId();
            double qty = input.readQuantity("Enter quantity to add (" + item.getUnitName() + "): ", item, false);
            manager.restockItem(id, qty);
            System.out.println(
                    " Successfully added " + qty + " " + item.getUnitName() + " to " + item.getName() + " stock.");
        } catch (ItemNotFoundException e) {
            System.out.println(" Error: " + e.getMessage());
        }
    }

    private static void handleDelete(InventoryManager manager, InputValidator input) {
        System.out.println("\n--- REMOVE/DELETE ITEM ---");
        Item item = input.readExistingItem("Enter Item ID to remove", manager);
        if (item == null)
            return;
        try {
            String itemId = item.getId();
            ItemDisplayFormatter.printItemDetails(item);
            if (item.getTotalStock() > 0.000000001) {
                System.out.println("Cannot delete an item with stock remaining.");
                return;
            }
            if (!input.readYN("Confirm deletion? (Y/N): ").equals("Y"))
                return;
            if (manager.deleteItem(itemId)) {
                System.out.println(" Item successfully deleted from catalog and inventory.txt.");
            }
        } catch (ItemNotFoundException e) {
            System.out.println(" Error: " + e.getMessage());
        }
    }
}
