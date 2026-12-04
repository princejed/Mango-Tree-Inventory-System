package hardwareStore;

public class ReceiptPrinter {
    public static String generateReceipt(Transaction transaction, String receiptNo) {
        String receipt = "\n========== SALES RECEIPT ==========\n";
        receipt += "Receipt: " + receiptNo + "\n";
        for (SaleLine line : transaction.getLineItems()) {
            Item item = line.getItem();
            receipt += String.format("%s | %.2f %s x PHP %.2f = PHP %.2f%n", item.getName(), line.getQuantitySold(),
                item.getUnitName(), item.getPricePerUnit(), line.getSubtotal());
        }
        receipt += String.format("TOTAL: PHP %.2f%n", transaction.calculateTotal());
        return receipt;
    }
}
