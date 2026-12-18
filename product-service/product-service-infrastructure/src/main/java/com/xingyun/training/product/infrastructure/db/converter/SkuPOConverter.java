package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;

/**
 * <p> @description SKU Domain <-> PO 转换器（静态 INSTANCE）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class SkuPOConverter {

    /** 静态转换器实例。 */
    public static final SkuPOConverter INSTANCE = new SkuPOConverter();

    private SkuPOConverter() {
    }

    /** 领域对象转 PO。 */
    public SkuPO toPO(Sku sku) {
        if (sku == null) {
            return null;
        }
        SkuPO po = new SkuPO();
        po.setId(sku.getId());
        po.setProductId(sku.getProductId());
        po.setSpec(sku.getSpec());
        po.setPrice(sku.getPrice());
        po.setStock(sku.getStock());
        po.setStatus(sku.getStatus());
        po.setCreatedAt(sku.getCreatedAt());
        po.setUpdatedAt(sku.getUpdatedAt());
        po.setVersion(sku.getVersion());
        return po;
    }

    /** PO 转领域对象。 */
    public Sku toDomain(SkuPO po) {
        if (po == null) {
            return null;
        }
        Sku sku = new Sku();
        sku.setId(po.getId());
        sku.setProductId(po.getProductId());
        sku.setSpec(po.getSpec());
        sku.setPrice(po.getPrice());
        sku.setStock(po.getStock());
        sku.setStatus(po.getStatus());
        sku.setCreatedAt(po.getCreatedAt());
        sku.setUpdatedAt(po.getUpdatedAt());
        sku.setVersion(po.getVersion());
        return sku;
    }
}