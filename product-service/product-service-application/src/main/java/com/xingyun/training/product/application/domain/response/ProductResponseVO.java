package com.xingyun.training.product.application.domain.response;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ProductResponseVO {
    private Long id;

    private String name;

    private Long categoryId;

    private String status;

    private Map<String, String> attributes;

    private List<SkuResponseVO> skus;
}
