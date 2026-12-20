package com.xingyun.training.product.domain.aggregate.product.root;

import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.Map;

/**
 * 商品聚合根：SPU 持有 SKU 实体，领域规则统一交给 ProductDomainService。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Product extends BaseEntity {
    /** 商品名称，创建时去首尾空格。 */
    private String name;
    /** 直接所属类目，仅保存编号，不将类目聚合装入商品。 */
    private Long categoryId;
    /** 真实卖家编号，只能来自已校验的 UserAbility 结果，不是登录账号编号。 */
    private Long sellerId;
    /** 商品生命周期状态，创建时固定为 DRAFT。 */
    private ProductStatus status;
    /** 商品属性快照，按直接类目的模板名称检查必填值。 */
    private Map<String, String> attributes;
    /** 聚合内部的完整规格集合，包含启用和禁用 SKU。 */
    private List<Sku> skus;
}
