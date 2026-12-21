package com.xingyun.training.product.application.domain.response.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 独立内部SKU查询的HTTP响应，不与商品内嵌六字段SkuVO混用。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
@Schema(description = "内部SKU详情及当前可售性")
public class SkuResponseVO {
    /** 真实SKU编号。 */
    @Schema(description = "SKU编号", example = "20")
    private Long id;
    /** 所属商品编号，不是SKU编号。 */
    @Schema(description = "所属商品编号", example = "10")
    private Long productId;
    /** 规格描述原样返回，允许null。 */
    @Schema(description = "可选规格描述", example = "红色/L")
    private String spec;
    /** 单价为Long整数分，允许零。 */
    @Schema(description = "单价，单位分", example = "9900")
    private Long price;
    /** 当前库存快照，允许零，不代表预占。 */
    @Schema(description = "当前库存快照", example = "5")
    private Integer stock;
    /** SKU自身启停，与商品上下架状态独立。 */
    @Schema(description = "SKU自身状态：1启用、0禁用", example = "1")
    private Integer status;
    /** 商品生命周期文本，保持既有契约。 */
    @Schema(description = "所属商品状态", allowableValues = {"DRAFT", "ON", "OFF"}, example = "ON")
    private String productStatus;
    /** 仅表示查询时至少可买一件；指定数量能否成功以实际扣减为准。 */
    @Schema(description = "商品ON且SKU启用且库存大于零；不保证指定数量足够", example = "true")
    private boolean sellable;
}
