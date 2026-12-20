package com.xingyun.training.product.application.domain.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ProductCreateRequestVO {
    @NotBlank
    @Size(max = 128)
    private String name;

    @NotNull
    @Positive
    private Long categoryId;

    private Map<String, String> attributes;

    @NotEmpty
    @Valid
    private List<@NotNull SkuRequestVO> skus;
}
