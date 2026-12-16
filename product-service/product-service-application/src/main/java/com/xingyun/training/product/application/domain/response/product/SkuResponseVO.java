package com.xingyun.training.product.application.domain.response.product;

import lombok.Data;

/**
 * <p> @description 交易规格 HTTP 响应。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class SkuResponseVO {

    /** 主键。 */
    private Long id;

    /** 所属商品 ID。 */
    private Long productId;

    /** 规格描述。 */
    private String spec;

    /** 规格单价，单位为分。 */
    private Long price;

    /** 库存件数。 */
    private Integer stock;

    /** 启停状态。 */
    private Integer status;
}
