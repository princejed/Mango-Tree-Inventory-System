package hardwareStore;

public class StockBatch {
    private double quantity;

    public StockBatch(double quantity) { this.quantity = quantity; }
    public double getQuantity() { return quantity; }
    public void deduct(double amount) { quantity -= amount; }
}
