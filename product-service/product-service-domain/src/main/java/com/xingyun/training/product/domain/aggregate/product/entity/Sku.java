package com.xingyun.training.product.domain.aggregate.product.entity;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description SKU 实体：规格、价格、库存。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Sku extends BaseEntity {

    /** 所属商品的主键。 */
    private Long productId;

    /** 销售规格描述。 */
    private String spec;

    /** SKU 单价。 */
    private Price price;

    /** SKU 库存数量。 */
    private Stock stock;

    /** 销售规格启停状态，1 启用，0 禁用。 */
    private CommonStatusEnum status;
}
