package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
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
    private Long sellerId;
    private Long categoryId;
    private ProductStatus status;
    private Map<String, String> attributes;
    private List<Sku> skus;
}
