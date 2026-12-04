package hardwareStore;

import java.util.Comparator;

public class ItemComparator implements Comparator<Item> {
    private InventoryManager.SortCriteria criteria;

    public ItemComparator(InventoryManager.SortCriteria criteria) {
        this.criteria = criteria;
    }

    @Override
    public int compare(Item first, Item second) {
        // Compare relative stock levels, not quantities with different units.
        if (criteria == InventoryManager.SortCriteria.RESTOCK_PRIORITY) {
            double firstRatio = first.getTotalStock() / first.getReorderLevel();
            double secondRatio = second.getTotalStock() / second.getReorderLevel();
            int order = Double.compare(firstRatio, secondRatio);
            if (order != 0)
                return order;
            return first.getId().compareTo(second.getId());
        }
        int nameOrder = first.getName().compareToIgnoreCase(second.getName());
        int priceOrder = Double.compare(first.getPricePerUnit(), second.getPricePerUnit());
        if (criteria == InventoryManager.SortCriteria.ALPHABETICAL)
            return nameOrder == 0 ? priceOrder : nameOrder;
        if (criteria == InventoryManager.SortCriteria.PRICE_DESC)
            priceOrder = -priceOrder;
        return priceOrder == 0 ? nameOrder : priceOrder;
    }
}
