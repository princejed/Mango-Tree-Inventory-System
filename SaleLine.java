package hardwareStore;

public class SaleLine {
    private Item item;
    private double quantitySold;

    public SaleLine(Item item, double quantitySold) {
        this.item = item;
        this.quantitySold = quantitySold;
    }

    public Item getItem() { return item; }
    public double getQuantitySold() { return quantitySold; }
    public void addQuantity(double quantity) { quantitySold += quantity; }
    public double getSubtotal() { return Math.round(item.getPricePerUnit() * quantitySold * 100) / 100.0; }
}
