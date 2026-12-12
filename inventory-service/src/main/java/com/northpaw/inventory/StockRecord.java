package com.northpaw.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "sku", "dc_name" }))
public class StockRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 20)
    private String sku;
    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;
    @Column(name = "dc_name", nullable = false, length = 100)
    private String dcName;
    @Column(nullable = false)
    private int quantityOnHand;
    @Column(nullable = false)
    private int reorderLevel;
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

    void apply(StockRequest r) {
        sku = r.sku();
        productName = r.productName();
        dcName = r.dcName();
        quantityOnHand = r.quantityOnHand();
        reorderLevel = r.reorderLevel();
        unitPrice = r.unitPrice();
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public String getDcName() {
        return dcName;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
