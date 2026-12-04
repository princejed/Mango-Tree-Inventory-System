package hardwareStore;

public class FixingItem extends Item {
    private double sizeMm;

    public FixingItem(String id, String name, double pricePerKg, String category, String unit, double sizeMm) {
        super(id, name, pricePerKg, category, unit);
        this.sizeMm = sizeMm;
    }

    public double getSpecification() { return sizeMm; }

    @Override
    public double getReorderLevel() { return (sizeMm >= 8.0) ? 10.0 : 5.0; }

    @Override
    public String getFormattedStock() {
        return super.getFormattedStock() + String.format(" (Size: %.1fmm)", sizeMm);
    }

    @Override
    public String getItemType() { return "Fixings"; }
}
