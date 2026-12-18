package com.xingyun.training.product.client.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "属性模板响应")
@Data
public class AttributeTemplateResponse {
    @Schema(description = "属性模板 ID", example = "1")
    private Long id;
    @Schema(description = "类目 ID", example = "1")
    private Long categoryId;
    @Schema(description = "属性名", example = "颜色")
    private String name;
    @Schema(description = "可选值列表")
    private List<String> options;
    @Schema(description = "是否 SKU 维度", example = "true")
    private Boolean skuDimension;
    @Schema(description = "是否必填", example = "true")
    private Boolean required;
}
