package com.logistica.returns.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReturnItemRequest {

    @NotBlank
    private String productId;

    @NotBlank
    private String productName;

    private String sku;

    @NotNull
    @Min(1)
    private Integer quantity;

    private BigDecimal unitPrice;

    private String reportedCondition;
}
