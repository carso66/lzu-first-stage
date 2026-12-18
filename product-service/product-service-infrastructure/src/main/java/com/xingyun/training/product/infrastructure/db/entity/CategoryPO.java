package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 类目持久化对象，对应表 category。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@TableName("category")
public class CategoryPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父类目 ID，根节点用 0。 */
    private Long parentId;

    /** 类目名称。 */
    private String name;

    /** 从 1 开始的类目层级。 */
    private Integer level;

    /** 同级排序值。 */
    private Integer sort;

    /** 启停状态，1 启用、0 禁用。 */
    private Integer status;

    /** 创建时间，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
