package com.xingyun.training.product.application.domain.response.product;

import lombok.Data;

import java.util.List;
import java.util.Map;

/** 商品 HTTP 响应 VO。 */
@Data
public class ProductVO {
    private Long id;
    private String name;
    private Long categoryId;
    private String status;
    private Map<String, String> attributes;
    private List<SkuVO> skus;
}
