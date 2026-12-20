package com.xingyun.training.product.domain.aggregate.product.entity;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.domain.model.BaseEntity;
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

    /** 所属聚合编号，在商品主表保存后回填。 */
    private Long productId;

    /** 可选规格描述，不解析内容，也不强制匹配属性模板可选值。 */
    private String spec;

    /** 非负整数分价格，不使用浮点数。 */
    private Price price;

    /** 非负库存快照，实际并发扣减由仓储条件更新负责。 */
    private Stock stock;

    /** SKU 自身启停状态，与商品上下架状态相互独立。 */
    private CommonStatus status;
}
