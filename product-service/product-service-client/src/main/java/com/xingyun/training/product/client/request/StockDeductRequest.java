package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 内部扣库存请求（供 W3 支付域）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class StockDeductRequest {

    /** SKU id */
    @NotNull(message = "SKU id 不能为空")
    private Long skuId;
    /** 扣减数量，至少 1 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;
}
