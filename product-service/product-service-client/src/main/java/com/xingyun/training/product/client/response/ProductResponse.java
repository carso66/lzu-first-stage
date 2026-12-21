package com.xingyun.training.product.client.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "商品响应")
@Data
public class ProductResponse {
    @Schema(description = "商品 ID", example = "1")
    private Long id;
    @Schema(description = "商品名", example = "iPhone 15")
    private String name;
    @Schema(description = "类目 ID", example = "1")
    private Long categoryId;
    @Schema(description = "商品状态（DRAFT / ON / OFF）", example = "ON")
    private String status;
    @Schema(description = "属性值（键=属性名，值=属性值）")
    private Map<String, String> attributes;
    @Schema(description = "SKU 列表")
    private List<SkuResponse> skus;
}
