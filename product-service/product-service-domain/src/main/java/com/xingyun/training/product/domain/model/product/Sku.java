package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description SKU 实体：规格、价格、库存。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Sku extends BaseEntity {
    private Long productId;
    private String spec;
    private Price price;
    private Stock stock;
    /** SKU 启停状态，0 为禁用，1 为启用。 */
    private Integer status;
}
