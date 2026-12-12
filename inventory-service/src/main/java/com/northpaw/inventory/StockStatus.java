package com.northpaw.inventory;

public enum StockStatus {
    OUT, LOW, OK;

    public static StockStatus of(int quantity, int reorderLevel) {
        if (quantity == 0)
            return OUT;
        return quantity <= reorderLevel ? LOW : OK;
    }

    /**
     * Units to order so that a low or empty shelf returns to twice its reorder
     * level.
     */
    public static int suggestedOrder(int quantity, int reorderLevel) {
        return of(quantity, reorderLevel) == OK ? 0 : Math.max(0, reorderLevel * 2 - quantity);
    }
}
