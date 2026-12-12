package com.northpaw;

import java.math.BigDecimal;

/** One stock record as sent to and received from the inventory service. */
public record StockItem(Long id, String sku, String productName, String dcName, int quantityOnHand,
        int reorderLevel, BigDecimal unitPrice, String status, int suggestedOrder) {

    static final int DEFAULT_REORDER_LEVEL = 25;

    static StockItem of(Inventory link) {
        ItemVariant v = link.getVariant();
        return new StockItem(null, v.getSku(), v.getItem().getName(), link.getDc().getName(),
                0, DEFAULT_REORDER_LEVEL, v.getUnitPrice(), null, 0);
    }

    /** Catalogue details from the other record, stock levels from this one. */
    StockItem withDetailsOf(StockItem other) {
        return new StockItem(id, other.sku, other.productName, other.dcName,
                quantityOnHand, reorderLevel, other.unitPrice, status, suggestedOrder);
    }

    StockItem withLevels(int quantity, int reorder) {
        return new StockItem(id, sku, productName, dcName, quantity, reorder, unitPrice, status, suggestedOrder);
    }

    boolean sameDetails(StockItem other) {
        return sku.equals(other.sku) && productName.equals(other.productName)
                && dcName.equals(other.dcName) && unitPrice.compareTo(other.unitPrice) == 0;
    }
}
