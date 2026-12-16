package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品聚合根：SPU + SKU。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Product extends BaseEntity {
    /** 商品名称。 */
    private String name;
    /** 所属类目 ID。 */
    private Long categoryId;
    /** 商品上下架状态。 */
    private ProductStatusEnum status;
    /** 按模板名保存的属性值。 */
    private Map<String, String> attributes;
    /** 商品下属的规格。 */
    private List<Sku> skus;
}
