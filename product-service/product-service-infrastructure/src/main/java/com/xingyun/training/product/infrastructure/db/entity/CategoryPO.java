package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 类目持久化对象，对应 category 表
 *
 * @author 令小刚
 * @date 2026-12-16
 */
@Data
@TableName("category")  // 指定对应的数据库表
public class CategoryPO {

    /** 数据库自增主键 **/
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父类目编号，顶级为 0 */
    private Long parentId;

    /** 类目名称 */
    private String name;

    /** 类目层级。*/
    private Integer level;

    /** 同级排序值 */
    private Integer sort;

    /** 启停状态：1 启用，0禁用 */
    private Integer status;

    /** 创建时间，毫秒 */
    private Long createdAt;

    /** 更新时间，毫秒 */
    private Long updatedAt;

    /** 版本号 */
    private Integer version;
}