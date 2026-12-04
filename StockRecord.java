package hardwareStore;

import java.util.LinkedList;
import java.util.Queue;

public class StockRecord {
    private Queue<StockBatch> batches = new LinkedList<StockBatch>();

    public String getBatchData() {
        String data = "";
        for (StockBatch batch : batches) {
            if (!data.isEmpty())
                data += ",";
            data += batch.getQuantity();
        }
        return data.isEmpty() ? "-" : data;
    }

    public double getTotal() {
        double total = 0;
        for (StockBatch batch : batches)
            total += batch.getQuantity();
        return total;
    }

    public void add(double quantity) {
        if (!(quantity > 0) || quantity == Double.POSITIVE_INFINITY)
            throw new IllegalArgumentException("Invalid stock quantity.");
        batches.offer(new StockBatch(quantity));
    }

    public void deduct(double quantity) throws InsufficientStockException {
        if (!(quantity > 0) || quantity == Double.POSITIVE_INFINITY)
            throw new IllegalArgumentException("Invalid sale quantity.");
        if (quantity - getTotal() > 0.000000001)
            throw new InsufficientStockException("Insufficient stock.");
        while (quantity > 0.000000001 && !batches.isEmpty()) {
            StockBatch first = batches.peek();
            if (first.getQuantity() - quantity > 0.000000001) {
                first.deduct(quantity);
                return;
            }
            quantity -= first.getQuantity();
            batches.poll();
        }
    }
}
