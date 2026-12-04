package hardwareStore;

import java.util.LinkedList;
import java.util.List;

public class Transaction {
    private String transactionId;
    private List<SaleLine> lineItems = new LinkedList<SaleLine>();

    public Transaction(String transactionId) {
        this.transactionId = transactionId;
    }

    public void addLineItem(Item item, double qty) {
        for (SaleLine line : lineItems) {
            if (line.getItem() == item) {
                line.addQuantity(qty);
                return;
            }
        }
        lineItems.add(new SaleLine(item, qty));
    }

    public double calculateTotal() {
        double total = 0;
        for (SaleLine line : lineItems)
            total += line.getSubtotal();
        return Math.round(total * 100) / 100.0;
    }

    public double getQuantityInCart(Item item) {
        for (SaleLine line : lineItems) {
            if (line.getItem() == item)
                return line.getQuantitySold();
        }
        return 0;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public List<SaleLine> getLineItems() {
        return lineItems;
    }
}
