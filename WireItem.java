package hardwareStore;

public class WireItem extends Item {
    private int wireGaugeAWG;

    public WireItem(String id, String name, double pricePerUnit, String category, String unit, int wireGaugeAWG) {
        super(id, name, pricePerUnit, category, unit);
        this.wireGaugeAWG = wireGaugeAWG;
    }

    public int getSpecification() { return wireGaugeAWG; }

    @Override
    public double getReorderLevel() { return (wireGaugeAWG <= 10) ? 12.0 : 6.0; }

    @Override
    public String getFormattedStock() {
        return super.getFormattedStock() + String.format(" (%d AWG)", wireGaugeAWG);
    }

    @Override
    public String getItemType() { return "Wiring & Cables"; }
}
