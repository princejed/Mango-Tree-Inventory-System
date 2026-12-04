package hardwareStore;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.LinkedList;
import java.util.List;

public class InventoryFileHandler {
    private final String filePath;
    private int lastItemNumber;

    public int getLastItemNumber() {
        return lastItemNumber;
    }

    public InventoryFileHandler(String filePath) {
        this.filePath = filePath;
    }

    public List<Item> loadInventory() {
        List<Item> items = new LinkedList<Item>();
        File file = new File(filePath);
        if (!file.exists())
            return items;
        int row = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                row++;
                if (line.startsWith("# LAST_ITEM_ID=")) {
                    int saved = Integer.parseInt(line.substring(15));
                    if (saved < 0)
                        throw new IllegalArgumentException("Invalid ID counter");
                    lastItemNumber = Math.max(lastItemNumber, saved);
                    continue;
                }
                if (line.trim().isEmpty() || line.startsWith("#"))
                    continue;
                String[] data = line.split("\\|");
                if (data.length != 6 && data.length != 9)
                    throw new IllegalArgumentException("Invalid field count");
                String id = data[0], name = data[1], category = data[2], unit = data[3];
                // Accept the previous category name when opening older inventory files.
                if (category.equalsIgnoreCase("Fasteners"))
                    category = "Fixings";
                int number = InventoryManager.itemNumber(id);
                lastItemNumber = Math.max(lastItemNumber, number);
                id = String.format("HW%03d", number);
                double price = Double.parseDouble(data[5]);
                String type = data.length == 9 ? data[6]
                        : unit.equalsIgnoreCase("Kilogram") ? "F" : unit.equalsIgnoreCase("Meter") ? "W" : "D";
                String spec = data.length == 9 ? data[7] : type.equals("F") ? "4" : type.equals("W") ? "14" : "10";
                Item item;
                if (type.equals("F"))
                    item = new FixingItem(id, name, price, category, unit, Double.parseDouble(spec));
                else if (type.equals("W"))
                    item = new WireItem(id, name, price, category, unit, Integer.parseInt(spec));
                else if (type.equals("D"))
                    item = new GeneralHardwareItem(id, name, price, category, unit, Integer.parseInt(spec));
                else
                    throw new IllegalArgumentException("Unknown item type");
                item.setPricePerUnit(price);
                if (data.length == 9) {
                    if (!data[8].equals("-"))
                        for (String batch : data[8].split(","))
                            item.addStock(Double.parseDouble(batch));
                } else {
                    double quantity = Double.parseDouble(data[4]);
                    if (!item.validQuantity(quantity))
                        throw new IllegalArgumentException("Invalid quantity");
                    if (quantity > 0)
                        item.addStock(quantity);
                }
                if (Math.abs(item.getTotalStock() - Double.parseDouble(data[4])) > 0.00001)
                    throw new IllegalArgumentException("Batch total mismatch");
                for (Item existing : items)
                    if (existing.getId().equalsIgnoreCase(id))
                        throw new IllegalArgumentException("Duplicate ID");
                items.add(item);
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Cannot load inventory at row " + row + ": " + e.getMessage());
        }
        return items;
    }

    public void saveInventory(List<Item> items, int lastItemNumber) {
        File temporary = new File(filePath + ".tmp");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(temporary))) {
            writer.write("# LAST_ITEM_ID=" + lastItemNumber);
            writer.newLine();
            for (Item item : items) {
                String type = "D";
                String spec = "" + (int) item.getReorderLevel();
                if (item instanceof FixingItem) {
                    type = "F";
                    spec = "" + ((FixingItem) item).getSpecification();
                } else if (item instanceof WireItem) {
                    type = "W";
                    spec = "" + ((WireItem) item).getSpecification();
                }
                writer.write(item.getId() + "|" + item.getName() + "|" + item.getCategory() + "|" + item.getUnitName()
                        + "|" + item.getTotalStock() + "|" + item.getPricePerUnit() + "|" + type + "|" + spec + "|"
                        + item.getBatchData());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot write inventory: " + e.getMessage());
        }
        try {
            Files.move(temporary.toPath(), new File(filePath).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot replace inventory: " + e.getMessage());
        }
    }
}
