package com.xingyun.training.product.domain.aggregate.category.root;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 类目聚合根：树、层级、状态。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Category extends BaseEntity {
    /** 父类目 ID，根节点用 0 表示。 */
    private Long parentId;
    /** 类目名称。 */
    private String name;
    /** 类目层级。 */
    private Integer level;
    /** 同级排序值。 */
    private Integer sort;
    /** 类目启停状态。 */
    private CommonStatusEnum status;
}
