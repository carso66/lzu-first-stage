package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * SKU 持久化对象。
 */
@Data
@TableName("sku")
public class SkuPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;

    private String spec;

    private Long price;

    private Integer stock;

    private Integer status;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}