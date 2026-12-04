package hardwareStore;

import java.io.*;
import java.util.*;

public class InventoryManager {
    private final List<Item> catalog;
    private final TreeMap<String, Item> itemsById;
    private int lastItemNumber;
    private final InventoryFileHandler fileHandler;
    private double dailyRevenue = 0.0;
    private final String salesLogPath;
    private final Stack<String> history = new Stack<String>();
    private final String historyPath = "inventory_history.txt";

    public InventoryManager() {
        this.salesLogPath = "sales_log.txt";
        this.fileHandler = new InventoryFileHandler("inventory.txt");
        this.catalog = new LinkedList<Item>();
        itemsById = new TreeMap<String, Item>();
        for (Item item : fileHandler.loadInventory()) {
            registerItem(item);
        }
        lastItemNumber = fileHandler.getLastItemNumber();
        loadHistory();
    }

    // Both collections store references to the same product objects.
    private void registerItem(Item item) {
        if (itemsById.containsKey(item.getId())) {
            throw new IllegalArgumentException("Duplicate product ID: " + item.getId());
        }
        catalog.add(item);
        itemsById.put(item.getId(), item);
    }

    public void createItem(Item item) {
        if (!item.getId().equals(generateNextItemId())) {
            throw new IllegalArgumentException("Product must use the next generated ID.");
        }
        registerItem(item);
        lastItemNumber = itemNumber(item.getId());
        fileHandler.saveInventory(catalog, lastItemNumber);
        recordHistory(
                "Added " + item.getId() + " | " + item.getName() + " | Initial stock: " + item.getFormattedStock());
    }

    public Item readItemById(String id) throws ItemNotFoundException {
        Item item = itemsById.get(id.toUpperCase());
        if (item != null)
            return item;
        throw new ItemNotFoundException("Item ID '" + id + "' not found.");
    }

    public boolean deleteItem(String id) throws ItemNotFoundException {
        Item item = readItemById(id);
        if (item.getTotalStock() > 0.000000001) {
            throw new IllegalArgumentException("Cannot delete a product with stock remaining.");
        }
        boolean removed = catalog.remove(item);
        if (removed) {
            itemsById.remove(item.getId());
            fileHandler.saveInventory(catalog, lastItemNumber);
            recordHistory("Removed " + item.getId() + " | " + item.getName());
        }
        return removed;
    }

    public void restockItem(String itemId, double quantity) throws ItemNotFoundException {
        Item item = readItemById(itemId);
        item.addStock(quantity);
        fileHandler.saveInventory(catalog, lastItemNumber);
        recordHistory("Restocked " + item.getId() + " | " + item.getName() + " | Added " + quantity + " "
                + item.getUnitName() + " | Balance: " + item.getFormattedStock());
    }

    public static int itemNumber(String id) {
        if (!id.startsWith("HW") || id.length() < 5)
            throw new IllegalArgumentException("Use HW followed by at least three digits.");
        for (int i = 2; i < id.length(); i++) {
            if (id.charAt(i) < '0' || id.charAt(i) > '9')
                throw new IllegalArgumentException("Use HW followed by at least three digits.");
        }
        int number = Integer.parseInt(id.substring(2));
        if (number <= 0 || !id.equals(String.format("HW%03d", number)))
            throw new IllegalArgumentException("Use a valid product ID, such as HW023.");
        return number;
    }

    public String generateNextItemId() {
        if (lastItemNumber == Integer.MAX_VALUE)
            throw new IllegalStateException("No more product IDs available.");
        return String.format("HW%03d", lastItemNumber + 1);
    }

    public List<Item> search(String keyword) {
        List<Item> results = new LinkedList<Item>();
        for (Item item : catalog) {
            if (item.matchesKeyword(keyword))
                results.add(item);
        }
        return results;
    }

    public enum SortCriteria {
        ALPHABETICAL, PRICE_ASC, PRICE_DESC, RESTOCK_PRIORITY
    }

    public List<Item> getItemsByCategory(String category) {
        List<Item> results = new LinkedList<Item>();
        for (Item item : catalog) {
            if (item.getCategory().equalsIgnoreCase(category))
                results.add(item);
        }
        return results;
    }

    public List<Item> getSortedCatalog(SortCriteria criteria) {
        List<Item> sorted = new LinkedList<Item>();
        sorted.addAll(catalog);
        Collections.sort(sorted, new ItemComparator(criteria));
        return sorted;
    }

    public void updateItem(String id, String name, double price, String category)
            throws ItemNotFoundException {
        Item item = readItemById(id);
        String previous = item.getName() + " | PHP " + item.getPricePerUnit() + " | " + item.getCategory();
        item.setPricePerUnit(price);
        item.setName(name);
        item.setCategory(category);
        fileHandler.saveInventory(catalog, lastItemNumber);
        recordHistory(
                "Updated " + id + " | From: " + previous + " | To: " + name + " | PHP " + price + " | " + category);
    }

    public void printTotalInventoryStockValue() {
        System.out.println("\n==================================================");
        System.out.println("          RETAIL INVENTORY VALUE REPORT      ");
        System.out.println("==================================================");

        if (catalog.isEmpty()) {
            System.out.println("Inventory is currently empty.");
            System.out.println("==================================================\n");
            return;
        }

        double grandTotalValue = 0.0;
        for (Item item : catalog)
            grandTotalValue += item.getTotalStockValue();
        System.out.println("Value Breakdown by Category:\n");
        for (String category : Main.CATEGORIES) {
            double value = 0;
            for (Item item : catalog) {
                if (item.getCategory().equalsIgnoreCase(category))
                    value += item.getTotalStockValue();
            }
            System.out.printf(" - %-28s : PHP %,12.2f\n", category, value);
        }

        System.out.println("--------------------------------------------------");
        System.out.printf(" Total Unique Items Registered : %d\n", catalog.size());
        System.out.println("--------------------------------------------------");
        System.out.printf(" TOTAL POTENTIAL RETAIL VALUE   : PHP %,12.2f\n", grandTotalValue);
        System.out.println("==================================================\n");
    }

    public void processTransaction(Transaction tx) throws InsufficientStockException, IOException {
        for (SaleLine line : tx.getLineItems()) {
            if (line.getQuantitySold() - line.getItem().getTotalStock() > 0.000000001) {
                throw new InsufficientStockException(
                        "Insufficient stock for " + line.getItem().getName());
            }
        }

        for (SaleLine line : tx.getLineItems()) {
            line.getItem().deductStockFIFO(line.getQuantitySold());
        }

        double total = tx.calculateTotal();
        this.dailyRevenue += total;

        fileHandler.saveInventory(catalog, lastItemNumber);
        try {
            logSaleToFile(tx);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Stock saved but sales log failed. Do not repeat the sale: " + tx.getTransactionId());
        }
    }

    private void logSaleToFile(Transaction tx) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(salesLogPath, true))) {
            writer.write("TX_ID: " + tx.getTransactionId() + " | Total: PHP " + tx.calculateTotal());
            writer.newLine();
            for (SaleLine line : tx.getLineItems()) {
                writer.write(line.getItem().getId() + " | " + line.getItem().getName() + " | " + line.getQuantitySold()
                        + " " + line.getItem().getUnitName() + " | PHP " + line.getSubtotal());
                writer.newLine();
            }
        }
    }

    public int getNextReceiptNumber() {
        int max = 0;
        if (!new File(salesLogPath).exists())
            return 1;
        try (BufferedReader reader = new BufferedReader(new FileReader(salesLogPath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("TX_ID: TX-")) {
                    int end = line.indexOf(" | ");
                    if (end < 0)
                        throw new IllegalArgumentException("Invalid transaction header");
                    int number = Integer.parseInt(line.substring(10, end));
                    if (number > max)
                        max = number;
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Cannot read sales log: " + e.getMessage());
        }
        return max + 1;
    }

    public void printDailyRevenueReportOnClose() {
        System.out.println("\n==================================================");
        System.out.println("          SESSION CLOSED - FINANCIAL REPORT       ");
        System.out.println(" Sales Summary File: " + salesLogPath);
        System.out.printf(" SESSION SALES REVENUE: PHP %,.2f\n", dailyRevenue);
        System.out.println("==================================================");
    }

    public void checkLowStock() {
        Queue<Item> urgent = new PriorityQueue<Item>(new ItemComparator(SortCriteria.RESTOCK_PRIORITY));
        for (Item item : catalog) {
            if (item.isLowStock())
                urgent.offer(item);
        }
        System.out.println("\n--- LOW-STOCK REPORT (MOST URGENT FIRST) ---");
        if (urgent.isEmpty())
            System.out.println("No products need restocking.");
        while (!urgent.isEmpty()) {
            Item item = urgent.poll();
            System.out.printf("%s | %s | %s | Available: %s | Reorder level: %.2f %s%n",
                    item.getTotalStock() == 0 ? "OUT OF STOCK" : "LOW STOCK",
                    item.getId(), item.getName(), item.getFormattedStock(),
                    item.getReorderLevel(), item.getUnitName());
        }
        System.out.println();
    }

    private void loadHistory() {
        if (!new File(historyPath).exists())
            return;
        try (BufferedReader reader = new BufferedReader(new FileReader(historyPath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty())
                    history.push(line);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read inventory history: " + e.getMessage());
        }
    }

    private void recordHistory(String entry) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyPath, true))) {
            writer.write(entry);
            writer.newLine();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Inventory already saved but history writing failed. Do not repeat the operation: "
                            + e.getMessage());
        }
        history.push(entry);
    }

    public void printHistory() {
        System.out.println("\n--- INVENTORY ACTIVITY (NEWEST FIRST) ---");
        if (history.isEmpty())
            System.out.println("No inventory changes recorded yet.");
        // Pop a copy so viewing the report does not erase the history.
        Stack<String> recent = new Stack<String>();
        for (String entry : history)
            recent.push(entry);
        while (!recent.isEmpty())
            System.out.println(recent.pop());
        System.out.println();
    }

    public boolean isEmpty() {
        return catalog.isEmpty();
    }

    public List<Item> getCatalog() {
        return new LinkedList<Item>(catalog);
    }
}
