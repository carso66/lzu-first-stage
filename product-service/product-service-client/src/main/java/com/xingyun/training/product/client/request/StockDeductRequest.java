package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "扣减库存请求")
@Data
public class StockDeductRequest {
    @Schema(description = "扣减数量", example = "1")
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;

    @Schema(description = "扣减请求编号：买家交易路径传，卖家不传（旧调用不传，保持兼容）",
            example = "ORDER20261224-1001-10")
    @Size(min = 1, max = 128, message = "扣减请求编号长度 1~128")
    private String deductRequestId;
}
