package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryCreateRequestVO {
    @PositiveOrZero
    private Long parentId;

    @NotBlank
    @Size(max = 64)
    private String name;

    private Integer sort;

    @Min(0)
    @Max(1)
    private Integer status;
}
