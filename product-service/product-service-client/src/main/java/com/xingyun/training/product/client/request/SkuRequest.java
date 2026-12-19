package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * <p> @description SKU 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuRequest {
    @NotBlank(message = "规格描述不能为空")
    private String spec;
    @NotNull(message = "价格不能为空")
    @Positive(message = "价格必须为正整数（分）")
    private Long price;
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
    @NotNull(message = "SKU 状态不能为空")
    @Min(value = 0, message = "SKU 状态只能为 0 或 1")
    @Max(value = 1, message = "SKU 状态只能为 0 或 1")
    private Integer status;
}
