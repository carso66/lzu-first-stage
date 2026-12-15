package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品聚合根（SPU）：类目、属性、售卖状态与 SKU 列表。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Product extends BaseEntity {

    /** 商品名称 */
    private String name;
    /** 所属类目 id */
    private Long categoryId;
    /** 售卖状态码（DRAFT/ON/OFF），见 ProductStatusEnum */
    private String status;
    /** 商品属性（属性名 -> 属性值） */
    private Map<String, String> attributes;
    /** 聚合内 SKU 列表 */
    private List<Sku> skus;
}
