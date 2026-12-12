package com.northpaw.inventory;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record StockRequest(
        @NotBlank @Size(max = 20) String sku,
        @NotBlank @Size(max = 100) String productName,
        @NotBlank @Size(max = 100) String dcName,
        @NotNull @Min(0) @Max(1_000_000) Integer quantityOnHand,
        @NotNull @Min(0) @Max(1_000_000) Integer reorderLevel,
        @NotNull @DecimalMin("0.01") @Digits(integer = 6, fraction = 2) BigDecimal unitPrice) {
}
