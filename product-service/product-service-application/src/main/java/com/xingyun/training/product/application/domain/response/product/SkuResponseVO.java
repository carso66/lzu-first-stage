package com.xingyun.training.product.application.domain.response.product;

import lombok.Data;

/**
 * <p> @description SKU HTTP 出参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuResponseVO {

    /** SKU id */
    private Long id;

    /** 所属商品 id */
    private Long productId;

    /** 规格描述 */
    private String spec;

    /** 单价，单位分 */
    private Long price;

    /** 当前库存 */
    private Integer stock;

    /** 状态码：1 可售 / 0 不可售 */
    private Integer status;
}