package com.northpaw;

import java.math.BigDecimal;
import java.util.List;

public record StockSummary(long totalUnits, BigDecimal totalValue, long lowCount, long outCount,
        List<Centre> centres, List<StockItem> items) {

    public record Centre(String dcName, long records, long units, BigDecimal value, long needsReorder) {
    }
}
