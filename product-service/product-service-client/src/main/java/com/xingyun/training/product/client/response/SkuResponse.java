package com.xingyun.training.product.client.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Schema(description = "SKU 响应")
@Data
public class SkuResponse {
    @Schema(description = "SKU ID", example = "1")
    private Long id;
    @Schema(description = "商品 ID", example = "1")
    private Long productId;
    @Schema(description = "规格描述", example = "红色-M")
    private String spec;
    @Schema(description = "价格（分）", example = "599900")
    private Long price;
    @Schema(description = "库存", example = "100")
    private Integer stock;
    @Schema(description = "状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
    @Schema(description = "商品名", example = "iPhone 15")
    private String productName;
}
