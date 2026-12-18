package com.xingyun.training.product.domain.aggregate.attribute.root;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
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
    private Long categoryId;
    private String name;
    private List<String> options;
    private Boolean skuDimension;
    private Boolean required;
}