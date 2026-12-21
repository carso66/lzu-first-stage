package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "新增类目请求")
@Data
public class CategoryCreateRequest {
    @Schema(description = "父类目 ID（空或 0 表示一级类目）", example = "0")
    private Long parentId;
    @Schema(description = "类目名", example = "手机")
    @NotBlank(message = "类目名不能为空")
    private String name;
    @Schema(description = "排序值（越小越靠前）", example = "1")
    private Integer sort;
    @Schema(description = "状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
}
