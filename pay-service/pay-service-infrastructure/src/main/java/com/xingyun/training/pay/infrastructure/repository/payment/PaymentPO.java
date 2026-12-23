package com.xingyun.training.pay.infrastructure.repository.payment;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * payment 表持久化对象（PO）。
 *
 * <p>status 存 {@code PaymentStatus} 枚举名；createdAt/updatedAt 为 epoch 毫秒；
 * version 仅作审计，不参与业务判断。idempotentKey 本轮存 orderNo，
 * 一订单一支付单由 uk_payment_order 唯一约束兜底。
 */
@Data
@TableName("payment")
public class PaymentPO {
    /** 自增主键，不对外暴露；保存后回填到领域对象 id。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 支付单号（业务唯一键）。 */
    private String paymentNo;
    /** 关联订单编号。 */
    private String orderNo;
    /** 支付金额（分）。 */
    private Long amount;
    /** 支付状态枚举名：INIT / SUCCESS / FAILED。 */
    private String status;
    /** 幂等键，本轮存 orderNo。 */
    private String idempotentKey;
    /** 创建时间（epoch 毫秒）。 */
    private Long createdAt;
    /** 最近更新时间（epoch 毫秒）。 */
    private Long updatedAt;
    /** 版本号：初始为 0，状态条件更新时 +1，不参与业务判断。 */
    private Integer version;
}
