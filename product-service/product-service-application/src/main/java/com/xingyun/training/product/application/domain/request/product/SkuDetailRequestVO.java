package com.xingyun.training.product.application.domain.request.product;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 内部 SKU 查询 HTTP 入参（供 W3 支付域）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuDetailRequestVO {

    /** SKU id */
    @NotNull(message = "SKU id 不能为空")
    private Long skuId;
}