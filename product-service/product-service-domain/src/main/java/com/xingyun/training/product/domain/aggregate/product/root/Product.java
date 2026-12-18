package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品聚合根：SPU + SKU。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Product extends BaseEntity {
    private String name;
    private Long categoryId;
    private ProductStatus status;
    private Map<String, String> attributes;
    private List<Sku> skus;
}