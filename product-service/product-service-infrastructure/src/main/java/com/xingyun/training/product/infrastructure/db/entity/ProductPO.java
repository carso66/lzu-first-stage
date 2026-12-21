package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品表 PO。
 */
@Data
@TableName("product")
public class ProductPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Long categoryId;

    /** DRAFT / ON / OFF */
    private String status;

    /** 属性键值，JSON 序列化字符串 */
    private String attributes;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
