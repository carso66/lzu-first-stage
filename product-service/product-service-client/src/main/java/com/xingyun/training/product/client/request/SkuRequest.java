package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "SKU 请求")
@Data
public class SkuRequest {
    @Schema(description = "规格描述", example = "红色-M")
    private String spec;
    @Schema(description = "价格（分）", example = "599900")
    @NotNull(message = "价格不能为空")
    @Min(value = 0, message = "价格不能为负")
    private Long price;
    @Schema(description = "库存", example = "100")
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
}
