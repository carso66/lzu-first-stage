package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * SKU 表 PO。
 */
@Data
@TableName("sku")
public class SkuPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;

    private String spec;

    /** 价格，单位：分 */
    private Long price;

    /** 库存，非负 */
    private Integer stock;

    /** 1 启用 / 0 禁用 */
    private Integer status;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
