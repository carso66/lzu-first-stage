package com.xingyun.training.product.client.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "类目响应")
@Data
public class CategoryResponse {
    @Schema(description = "类目 ID", example = "1")
    private Long id;
    @Schema(description = "父类目 ID", example = "0")
    private Long parentId;
    @Schema(description = "类目名", example = "手机")
    private String name;
    @Schema(description = "层级（1 一级 / 2 二级）", example = "1")
    private Integer level;
    @Schema(description = "排序值", example = "1")
    private Integer sort;
    @Schema(description = "状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
    @Schema(description = "子类目列表")
    private List<CategoryResponse> children = new ArrayList<>();
}
