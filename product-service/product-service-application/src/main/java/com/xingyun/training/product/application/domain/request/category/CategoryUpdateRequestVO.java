package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/** 修改类目 HTTP 请求 VO，null 表示保留原值。 */
@Data
public class CategoryUpdateRequestVO {
    private Long parentId;
    private String name;
    private Integer sort;
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
