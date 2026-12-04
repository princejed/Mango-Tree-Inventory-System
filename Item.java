package hardwareStore;

interface Searchable {
    boolean matchesKeyword(String keyword);
}

public abstract class Item implements Searchable {
    private final String id;
    private String name;
    private double pricePerUnit;
    private String category;
    private final String unitName;
    private final StockRecord stockRecord = new StockRecord();

    public Item(String id, String name, double pricePerUnit, String category, String unitName) {
        this.id = id;
        this.name = name;
        this.pricePerUnit = pricePerUnit;
        this.category = category;
        this.unitName = unitName;
    }

    public boolean isLowStock() {
        return getTotalStock() <= getReorderLevel();
    }

    public abstract double getReorderLevel();

    public String getFormattedStock() {
        double stock = getTotalStock();
        if (stock % 1 == 0)
            return String.format("%.0f %s", stock, unitName);
        return String.format("%.2f %s", stock, unitName);
    }

    public abstract String getItemType();

    public double getTotalStock() {
        return stockRecord.getTotal();
    }

    public double getTotalStockValue() {
        return getTotalStock() * pricePerUnit;
    }

    public String getBatchData() {
        return stockRecord.getBatchData();
    }

    public boolean allowsFraction() {
        return unitName.equalsIgnoreCase("Kilogram") || unitName.equalsIgnoreCase("Meter")
                || unitName.equalsIgnoreCase("Cubic Meter") || unitName.equalsIgnoreCase("Liter");
    }

    public boolean validQuantity(double quantity) {
        return quantity >= 0 && quantity <= 100000000
                && Math.abs(quantity * 100 - Math.round(quantity * 100)) < 0.00001
                && (allowsFraction() || quantity % 1 == 0);
    }

    public void addStock(double quantity) {
        if (!validQuantity(quantity))
            throw new IllegalArgumentException("Invalid quantity for " + unitName);
        stockRecord.add(quantity);
    }

    public void deductStockFIFO(double quantity) throws InsufficientStockException {
        stockRecord.deduct(quantity);
    }

    @Override
    public boolean matchesKeyword(String keyword) {
        String lower = keyword.toLowerCase();
        return id.toLowerCase().contains(lower) ||
                name.toLowerCase().contains(lower) ||
                category.toLowerCase().contains(lower) ||
                getItemType().toLowerCase().contains(lower);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPricePerUnit() {
        return pricePerUnit;
    }

    public String getCategory() {
        return category;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPricePerUnit(double pricePerUnit) {
        if (!(pricePerUnit > 0) || pricePerUnit == Double.POSITIVE_INFINITY)
            throw new IllegalArgumentException("Price must be positive and finite.");
        this.pricePerUnit = pricePerUnit;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
