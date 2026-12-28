package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description Payment 持久化对象，对应表 payment。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@TableName("payment")
public class PaymentPO {

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 业务支付单号 */
    private String paymentNo;
    /** 关联订单号，每单最多一笔支付 */
    private String orderNo;
    /** 订单应付金额，单位分 */
    private Long amount;
    /** 支付状态编码 */
    private String status;
    /** 保留字段，本期不参与唯一性判定 */
    private String idempotentKey;
    /** 创建时间，毫秒 */
    private Long createdAt;
    /** 更新时间，毫秒 */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
