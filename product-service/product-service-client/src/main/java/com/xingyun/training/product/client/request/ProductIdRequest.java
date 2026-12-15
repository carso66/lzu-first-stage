package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 仅携带商品 id 的请求：复用于商品详情、上架、下架。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductIdRequest {

    /** 商品 id */
    @NotNull(message = "商品 id 不能为空")
    private Long id;
}
