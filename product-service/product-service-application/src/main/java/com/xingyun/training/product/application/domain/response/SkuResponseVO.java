package com.xingyun.training.product.application.domain.response;

import lombok.Data;

@Data
public class SkuResponseVO {
    private Long id;

    private Long productId;

    private String spec;

    private Long price;

    private Integer stock;

    private Integer status;
}
