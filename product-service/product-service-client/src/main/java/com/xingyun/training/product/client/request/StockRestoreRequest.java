package com.xingyun.training.product.client.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * <p> @description 回补库存请求。
 *
 * @author : 训练项目组
 * @date : 2026-12-24
 **/
@Schema(description = "回补库存请求")
@Data
public class StockRestoreRequest {
    @Schema(description = "回补数量", example = "1")
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;

    @Schema(description = "扣减请求编号：买家补偿必传，卖家手动补库存不传", example = "ORDER20261224-1001-10")
    @Size(min = 1, max = 128, message = "扣减请求编号长度 1~128")
    private String deductRequestId;
}