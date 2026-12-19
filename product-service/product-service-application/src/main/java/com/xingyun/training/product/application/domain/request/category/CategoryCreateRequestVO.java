package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 新增类目 HTTP 请求 VO，不接收 status。 */
@Data
public class CategoryCreateRequestVO {
    private Long parentId;
    @NotBlank(message = "类目名不能为空")
    private String name;
    private Integer sort;
}
