package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 类目表 PO。
 */
@Data
@TableName("category")
public class CategoryPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    private String name;

    private Integer level;

    private Integer sort;

    /** 1 启用 / 0 禁用 */
    private Integer status;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
