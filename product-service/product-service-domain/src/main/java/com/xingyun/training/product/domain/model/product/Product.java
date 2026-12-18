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
    /** 所属类目 ID。 */
    private Long categoryId;
    private ProductStatus status;
    /** 商品填写的属性值。 */
    private Map<String, String> attributes;
    /** 商品下的规格列表。 */
    private List<Sku> skus;
}
