package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "新增属性模板请求")
@Data
public class AttributeTemplateCreateRequest {
    @Schema(description = "类目 ID", example = "1")
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    @Schema(description = "属性名（同一类目下唯一）", example = "颜色")
    @NotBlank(message = "属性名不能为空")
    private String name;
    @Schema(description = "可选值列表")
    private List<String> options;
    @Schema(description = "是否 SKU 维度", example = "true")
    private Boolean skuDimension;
    @Schema(description = "是否必填", example = "true")
    private Boolean required;
}
