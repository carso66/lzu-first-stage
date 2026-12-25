package com.xingyun.training.product.domain.aggregate.product.entity;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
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
    private Long price;
    private Integer stock;
    private Integer status;
    /** 商品名（仅查询回填，不落 sku 表） */
    private String productName;
}