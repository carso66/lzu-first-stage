package com.xingyun.training.product.domain.aggregate.attribute.root;

import com.xingyun.training.product.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * <p> @description 属性模板聚合根。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class AttributeTemplate extends BaseEntity {
    /** 所属类目编号，仅保存编号引用，不把类目树放入模板聚合。 */
    private Long categoryId;

    /** 属性名称，创建时去首尾空格，同一类目下不允许重名。 */
    private String name;

    /** 可选值列表；创建时未提供则为空，不解析成 SKU 组合。 */
    private List<String> options;

    /** 是否规格维度；创建时未提供默认 false。 */
    private Boolean skuDimension;

    /** 是否必填；创建时未提供默认 false，商品发布时再按此标记校验属性值。 */
    private Boolean required;
}
