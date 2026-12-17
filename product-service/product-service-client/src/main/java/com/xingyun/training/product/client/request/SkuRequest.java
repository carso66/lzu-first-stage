package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class SkuRequest {
    @NotBlank(message = "规格不能为空")
    private String spec;
    @NotNull(message = "价格不能为空")
    @Min(value = 1, message = "价格至少为 1 分")
    private Long price;
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;

    /** SKU 启停状态，0 为禁用，1 为启用，省略时由发布流程默认启用。 */
    @Min(value = 0, message = "SKU 状态只能为 0 或 1")
    @Max(value = 1, message = "SKU 状态只能为 0 或 1")
    private Integer status;
}
