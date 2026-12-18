package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 类目持久化对象，对应表 category。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("category")
public class CategoryPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String name;
    private Integer level;
    private Integer sort;
    private Integer status;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}
