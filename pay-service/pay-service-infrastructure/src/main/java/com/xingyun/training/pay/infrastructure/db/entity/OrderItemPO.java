package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 订单明细表 PO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@TableName("order_item")
public class OrderItemPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long skuId;

    private String productName;

    private Long price;

    private Integer quantity;

    private Long amount;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
