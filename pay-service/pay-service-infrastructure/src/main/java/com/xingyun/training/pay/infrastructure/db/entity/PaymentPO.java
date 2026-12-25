package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 支付单表的持久化对象。
 * <p>W3 本轮第 5 步新增，对应 {@code payment}。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Data
@TableName("payment")
public class PaymentPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 支付单号，唯一。 */
    private String paymentNo;

    /** 关联订单号，每个订单最多有一张支付单。 */
    private String orderNo;

    /** 应付金额，单位为分。 */
    private Long amount;

    /** 支付状态名称。 */
    private String status;

    /** 预留的幂等键。 */
    private String idempotentKey;

    /** 创建时间戳，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间戳，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
