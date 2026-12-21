package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "发布商品请求")
@Data
public class ProductCreateRequest {
    @Schema(description = "商品名", example = "iPhone 15")
    @NotBlank(message = "商品名不能为空")
    private String name;
    @Schema(description = "类目 ID", example = "1")
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    @Schema(description = "属性值（键=属性名，值=属性值）")
    private Map<String, String> attributes;
    @Schema(description = "SKU 列表")
    @NotEmpty(message = "至少一个 SKU")
    private List<SkuRequest> skus;
}
