package com.xingyun.training.product.domain.aggregate.attribute.root;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * <p> @description 属性模板聚合根。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class AttributeTemplate extends BaseEntity {
    /** 所属类目 ID。 */
    private Long categoryId;
    /** 属性名称。 */
    private String name;
    /** 可选属性值。 */
    private List<String> options;
    /** 是否参与规格区分。 */
    private Boolean skuDimension;
    /** 是否必填。 */
    private Boolean required;
}
