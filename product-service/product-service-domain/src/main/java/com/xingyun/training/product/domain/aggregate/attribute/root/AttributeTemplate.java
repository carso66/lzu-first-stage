package com.xingyun.training.product.domain.aggregate.attribute.root;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * <p> @description 属性模板聚合根（属性池）：属性名、可选值、是否规格维度；
 * <p> 属性本身不绑定类目，也不记录必填性——那是「类目-属性关系」上的事。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class AttributeTemplate extends BaseEntity {

    /** 属性名，属性池内唯一 */
    private String name;
    /** 可选值列表 */
    private List<String> options;
    /** 是否为销售规格维度（影响 SKU 展开） */
    private Boolean skuDimension;
}
