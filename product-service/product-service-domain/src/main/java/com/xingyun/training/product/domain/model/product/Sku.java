package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description SKU 实体：规格、单价值对象、库存值对象与启停状态。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Sku extends BaseEntity {
    private Long productId;
    private String spec;
    private Price price;
    private Stock stock;
    private Integer status;
}
