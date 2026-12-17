package com.xingyun.training.product.common.domain.dto.sku;

import lombok.Data;

/**
 * SKU 数据传输对象。
 */
@Data
public class SkuDTO {

    /** SKU编号 */
    private Long id;

    /** 所属商品编号 */
    private Long productId;

    /** 规格信息 */
    private String spec;

    /** 价格，单位为分 */
    private Long price;

    /** 库存数量 */
    private Integer stock;

    /** 状态，1启用，0禁用 */
    private Integer status;
}