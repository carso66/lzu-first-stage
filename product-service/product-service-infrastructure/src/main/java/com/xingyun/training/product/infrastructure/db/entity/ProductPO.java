package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品持久化对象。
 */
@Data
@TableName("product")
public class ProductPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Long sellerId;

    private Long categoryId;

    private String status;

    private String attributes;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
