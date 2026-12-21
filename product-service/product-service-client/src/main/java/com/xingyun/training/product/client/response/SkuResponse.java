package com.xingyun.training.product.client.response;

import lombok.Data;

/**
 * 内部SKU查询契约，SKU启停与商品上下架分别返回；可售性只表示查询时至少可买一件。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class SkuResponse {
    /** SKU编号。 */
    private Long id;
    /** 所属商品编号。 */
    private Long productId;
    /** 规格描述，原样返回，不解析规格组合。 */
    private String spec;
    /** 单价，整数分，允许零。 */
    private Long price;
    /** 当前库存快照，允许零，不代表已预占。 */
    private Integer stock;
    /** SKU自身启停：1启用、0禁用，不混入商品状态。 */
    private Integer status;
    /** 所属商品状态：DRAFT、ON、OFF。 */
    private String productStatus;
    /** 商品ON且SKU启用且库存大于零；具体数量能否扣减以条件更新结果为准。 */
    private boolean sellable;
}
