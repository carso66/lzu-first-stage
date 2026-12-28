package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class StockDeductRequestVO {
    @NotNull
    @Positive
    private Integer quantity;

    /** 可选，传入后启用幂等扣减和全量回补。 */
    @Pattern(regexp = "[A-Za-z0-9_-]{1,128}")
    private String deductRequestId;
}
