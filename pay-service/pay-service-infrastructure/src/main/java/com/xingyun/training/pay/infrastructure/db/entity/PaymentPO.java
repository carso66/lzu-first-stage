package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 支付单表 PO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@TableName("payment")
public class PaymentPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String paymentNo;

    private String orderNo;

    private Long amount;

    private String status;

    private String idempotentKey;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
