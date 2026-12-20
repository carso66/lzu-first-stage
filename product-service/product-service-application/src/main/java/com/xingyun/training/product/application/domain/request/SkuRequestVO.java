package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SkuRequestVO {
    @Size(max = 128)
    private String spec;

    @NotNull
    @Positive
    private Long price;

    @NotNull
    @PositiveOrZero
    private Integer stock;
}
