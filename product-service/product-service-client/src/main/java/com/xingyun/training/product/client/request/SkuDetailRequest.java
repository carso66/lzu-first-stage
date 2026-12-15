package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 内部 SKU 查询请求（供 W3 支付域）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuDetailRequest {

    /** SKU id */
    @NotNull(message = "SKU id 不能为空")
    private Long skuId;
}
