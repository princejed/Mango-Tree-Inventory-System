package hardwareStore;

public class GeneralHardwareItem extends Item {
    private int lowStockThreshold;

    public GeneralHardwareItem(String id, String name, double price, String category, String unit, int threshold) {
        super(id, name, price, category, unit);
        this.lowStockThreshold = threshold;
    }

    @Override
    public double getReorderLevel() { return lowStockThreshold; }

    @Override
    public String getItemType() { return "General Hardware"; }
}
