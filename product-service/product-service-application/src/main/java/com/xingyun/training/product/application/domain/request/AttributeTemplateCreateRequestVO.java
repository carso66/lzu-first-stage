package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class AttributeTemplateCreateRequestVO {
    @NotNull
    @Positive
    private Long categoryId;

    @NotBlank
    @Size(max = 64)
    private String name;

    private List<String> options;

    private Boolean skuDimension;

    private Boolean required;
}
