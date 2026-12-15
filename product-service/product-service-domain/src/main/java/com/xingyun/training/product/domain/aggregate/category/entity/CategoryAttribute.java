package com.xingyun.training.product.domain.aggregate.category.entity;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 类目-属性关系实体：只持有属性 id 的标识引用，不持有属性聚合根；
 * <p> 必填性与排序属于「类目对该属性的使用方式」，因此挂在关系上而不在属性上。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class CategoryAttribute extends BaseEntity {

    /** 类目 id */
    private Long categoryId;
    /** 属性 id（对属性聚合的标识引用） */
    private Long attributeId;
    /** 该属性在此类目下是否必填 */
    private Boolean required;
    /** 该类目下的展示顺序 */
    private Integer sort;
}
