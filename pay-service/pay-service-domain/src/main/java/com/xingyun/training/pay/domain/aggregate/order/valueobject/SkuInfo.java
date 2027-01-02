package com.xingyun.training.pay.domain.aggregate.order.valueobject;

import lombok.Data;

/**
 * <p> @description SKU 值对象：跨域返回的只读信息。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class SkuInfo {
    private Long skuId;
    private Long productId;
    private String productName;
    private String spec;
    private Long price;
    private Integer stock;
    private Integer status;
}
