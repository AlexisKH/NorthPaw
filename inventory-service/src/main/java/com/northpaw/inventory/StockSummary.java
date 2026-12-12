package com.northpaw.inventory;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public record StockSummary(long totalUnits, BigDecimal totalValue, long lowCount, long outCount,
        List<CentreSummary> centres, List<StockResponse> items) {

    public record CentreSummary(String dcName, long records, long units, BigDecimal value, long needsReorder) {
    }

    public static StockSummary of(List<StockResponse> all, String dc, StockStatus status) {
        List<StockResponse> items = all.stream()
                .filter(s -> dc == null || dc.isBlank() || s.dcName().equalsIgnoreCase(dc))
                .filter(s -> status == null || s.status() == status)
                .sorted(Comparator.comparing(StockResponse::status)
                        .thenComparing(StockResponse::dcName)
                        .thenComparing(StockResponse::productName)
                        .thenComparing(StockResponse::sku))
                .toList();

        List<CentreSummary> centres = items.stream()
                .collect(Collectors.groupingBy(StockResponse::dcName, TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(e -> new CentreSummary(e.getKey(), e.getValue().size(), units(e.getValue()),
                        value(e.getValue()),
                        e.getValue().stream().filter(s -> s.status() != StockStatus.OK).count()))
                .toList();

        return new StockSummary(units(items), value(items),
                items.stream().filter(s -> s.status() == StockStatus.LOW).count(),
                items.stream().filter(s -> s.status() == StockStatus.OUT).count(),
                centres, items);
    }

    private static long units(List<StockResponse> list) {
        return list.stream().mapToLong(StockResponse::quantityOnHand).sum();
    }

    private static BigDecimal value(List<StockResponse> list) {
        return list.stream()
                .map(s -> s.unitPrice().multiply(BigDecimal.valueOf(s.quantityOnHand())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
