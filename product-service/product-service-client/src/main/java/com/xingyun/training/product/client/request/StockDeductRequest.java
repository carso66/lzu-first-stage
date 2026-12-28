package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class StockDeductRequest {
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;

    /** 可选，传入后启用幂等扣减和全量回补。 */
    @Pattern(regexp = "[A-Za-z0-9_-]{1,128}")
    private String deductRequestId;
}
