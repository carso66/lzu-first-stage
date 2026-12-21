package com.xingyun.training.product.application.domain.response;

import lombok.Data;

import java.util.List;

@Data
public class AttributeTemplateResponseVO {
    private Long id;

    private Long categoryId;

    private String name;

    private List<String> options;

    private Boolean skuDimension;

    private Boolean required;
}
