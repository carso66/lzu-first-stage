package com.xingyun.training.product.application.domain.request.attribute;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** 新增属性模板 HTTP 请求 VO。 */
@Data
public class AttributeTemplateCreateRequestVO {
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    @NotBlank(message = "属性名不能为空")
    private String name;
    private List<String> options;
    private Boolean skuDimension;
    private Boolean required;
}
