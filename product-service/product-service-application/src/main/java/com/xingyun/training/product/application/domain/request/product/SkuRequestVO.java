package com.xingyun.training.product.application.domain.request.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description SKU HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuRequestVO {

    /** 规格描述，如 颜色:白;尺码:M */
    private String spec;

    /** 单价，单位分，必须为正整数 */
    @NotNull(message = "价格不能为空")
    @Min(value = 1, message = "价格必须为正整数（分）")
    private Long price;

    /** 库存，非负 */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
}