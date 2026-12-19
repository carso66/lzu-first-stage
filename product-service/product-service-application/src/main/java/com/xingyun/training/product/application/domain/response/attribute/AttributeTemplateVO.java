package com.xingyun.training.product.application.domain.response.attribute;

import lombok.Data;

import java.util.List;

/** 属性模板 HTTP 响应 VO。 */
@Data
public class AttributeTemplateVO {
    private Long id;
    private Long categoryId;
    private String name;
    private List<String> options;
    private Boolean skuDimension;
    private Boolean required;
}
