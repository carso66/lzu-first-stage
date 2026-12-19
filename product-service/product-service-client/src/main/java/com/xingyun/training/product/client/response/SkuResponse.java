package com.xingyun.training.product.client.response;

import lombok.Data;

/**
 * <p> @description 响应的消息结果。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SkuResponse {
    private Long id;
    private Long productId;
    private String spec;
    private Long price;
    private Integer stock;
    private Integer status;
    /** 所属商品状态：DRAFT / ON / OFF。 */
    private String productStatus;
    /** 派生可售状态：productStatus == ON && status == 1 && stock > 0。 */
    private Boolean available;
}
