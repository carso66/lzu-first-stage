package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.common.util.JsonUtils;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;

/**
 * <p> @description 商品 Domain <-> PO 转换器（静态 INSTANCE，含 attributes JSON 与状态枚举互转）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class ProductPOConverter {

    /** 静态转换器实例。 */
    public static final ProductPOConverter INSTANCE = new ProductPOConverter();

    private ProductPOConverter() {
    }

    /** 领域对象转 PO（SKU 单独存表，不在此映射）。 */
    public ProductPO toPO(Product product) {
        if (product == null) {
            return null;
        }
        ProductPO po = new ProductPO();
        po.setId(product.getId());
        po.setName(product.getName());
        po.setCategoryId(product.getCategoryId());
        po.setStatus(product.getStatus() == null ? null : product.getStatus().name());
        po.setAttributes(JsonUtils.toJson(product.getAttributes()));
        po.setCreatedAt(product.getCreatedAt());
        po.setUpdatedAt(product.getUpdatedAt());
        po.setVersion(product.getVersion());
        return po;
    }

    /** PO 转领域对象（SKU 由仓储单独回填）。 */
    public Product toDomain(ProductPO po) {
        if (po == null) {
            return null;
        }
        Product product = new Product();
        product.setId(po.getId());
        product.setName(po.getName());
        product.setCategoryId(po.getCategoryId());
        product.setStatus(po.getStatus() == null ? null : ProductStatus.valueOf(po.getStatus()));
        product.setAttributes(JsonUtils.toMap(po.getAttributes()));
        product.setCreatedAt(po.getCreatedAt());
        product.setUpdatedAt(po.getUpdatedAt());
        product.setVersion(po.getVersion());
        return product;
    }
}