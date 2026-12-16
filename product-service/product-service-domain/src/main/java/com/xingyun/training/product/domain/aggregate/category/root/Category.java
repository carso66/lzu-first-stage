package com.xingyun.training.product.domain.aggregate.category.root;  // 这一串既是Java类分类的文件夹，又是类的地址

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 类目聚合根：树、层级、状态。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data  // 为这个类的所有字段自动生成 getter、setter、toString()、equals()、hashCode()，以及针对 final/@NonNull 字段的构造方法。
@EqualsAndHashCode(callSuper = true)  // Lombok 注解，专门控制 equals() 和 hashCode() 的生成方式
public class Category extends BaseEntity {
    private Long parentId;  // 父类编号
    private String name;  // 名称
    private Integer level;  // 层级
    private Integer sort;   // 排序
    private CommonStatus status;  // 状态
}
