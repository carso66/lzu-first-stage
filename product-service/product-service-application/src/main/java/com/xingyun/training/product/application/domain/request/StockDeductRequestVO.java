package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class StockDeductRequestVO {
    @NotNull
    @Positive
    private Integer quantity;
}
