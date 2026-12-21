package com.xingyun.training.product.application.domain.request.sku;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 内部扣库存 HTTP 请求 VO。 */
@Data
public class StockDeductRequestVO {
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;
}
