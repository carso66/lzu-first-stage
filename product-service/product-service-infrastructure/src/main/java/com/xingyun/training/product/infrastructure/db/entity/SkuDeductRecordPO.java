package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * SKU 扣减记录表 PO。
 */
@Data
@TableName("sku_deduct_record")
public class SkuDeductRecordPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deductRequestId;

    private Long skuId;

    private Integer quantity;

    private Long buyerId;

    private Long accountId;

    private String status;

    private Long createdAt;

    private Long updatedAt;
}