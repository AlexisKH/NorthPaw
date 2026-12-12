package com.northpaw.inventory;

import java.math.BigDecimal;

public record StockResponse(Long id, String sku, String productName, String dcName,
        int quantityOnHand, int reorderLevel, BigDecimal unitPrice,
        StockStatus status, int suggestedOrder) {

    static StockResponse from(StockRecord r) {
        return new StockResponse(r.getId(), r.getSku(), r.getProductName(), r.getDcName(),
                r.getQuantityOnHand(), r.getReorderLevel(), r.getUnitPrice(),
                StockStatus.of(r.getQuantityOnHand(), r.getReorderLevel()),
                StockStatus.suggestedOrder(r.getQuantityOnHand(), r.getReorderLevel()));
    }
}
