package com.xingyun.training.product.application.domain.response.product;

import lombok.Data;

/** SKU HTTP 响应 VO。 */
@Data
public class SkuVO {
    private Long id;
    private Long productId;
    private String spec;
    private Long price;
    private Integer stock;
    private Integer status;
    private String productStatus;
    private Boolean available;
}
