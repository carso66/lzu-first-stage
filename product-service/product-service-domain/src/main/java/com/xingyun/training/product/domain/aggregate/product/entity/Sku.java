package com.xingyun.training.product.domain.aggregate.product.entity;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description SKU 实体（最小可售卖单元）：规格 + 价格值对象 + 库存值对象。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Sku extends BaseEntity {

    /** 所属商品 id */
    private Long productId;
    /** 规格描述，如 颜色:白;尺码:M */
    private String spec;
    /** 价格（分） */
    private Price price;
    /** 库存 */
    private Stock stock;
    /** 售卖状态码（1 可售 / 0 不可售），见 CommonStatusEnum */
    private Integer status;
}
