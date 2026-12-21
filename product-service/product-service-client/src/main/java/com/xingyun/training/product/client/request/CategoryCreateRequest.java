package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 新增类目请求参数，不接收 status（新增固定启用）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryCreateRequest {
    private Long parentId;
    @NotBlank(message = "类目名不能为空")
    private String name;
    private Integer sort;
}
