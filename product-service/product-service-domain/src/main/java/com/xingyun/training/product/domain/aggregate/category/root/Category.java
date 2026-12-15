package com.xingyun.training.product.domain.aggregate.category.root;

import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 类目聚合根：多叉树节点，顶级 parentId = 0、level = 1；
 * <p> 聚合内持有本类目使用的属性关系（CategoryAttribute），关系里只存 attributeId。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Category extends BaseEntity {

    /** 父类目 id，顶级为 0 */
    private Long parentId;
    /** 类目名称，同级唯一 */
    private String name;
    /** 层级，顶级为 1，子级 = 父级 + 1 */
    private Integer level;
    /** 排序值 */
    private Integer sort;
    /** 启停状态码（1 启用 / 0 禁用），见 CommonStatusEnum */
    private Integer status;
    /** 聚合内属性绑定关系（一个类目可挂多个属性） */
    private List<CategoryAttribute> attributes = new ArrayList<>();
}
