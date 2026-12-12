package com.northpaw.inventory;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRepository extends JpaRepository<StockRecord, Long> {
    List<StockRecord> findBySku(String sku);

    boolean existsBySkuAndDcName(String sku, String dcName);

    boolean existsBySkuAndDcNameAndIdNot(String sku, String dcName, Long id);
}
