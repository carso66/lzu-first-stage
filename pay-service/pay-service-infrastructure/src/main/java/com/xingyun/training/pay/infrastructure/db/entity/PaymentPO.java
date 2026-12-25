package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * payment 单表持久化对象，订单号唯一约束保证同订单最多一张支付单。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Data
@TableName("payment")
public class PaymentPO {

    /** 数据库自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一业务支付单号。 */
    private String paymentNo;

    /** 唯一关联业务订单号。 */
    private String orderNo;

    /** 支付金额，单位分，来源于订单。 */
    private Long amount;

    /** 数据库状态名称，转换器负责映射领域枚举。 */
    private String status;

    /** 内部幂等追踪字段，不能替代订单号唯一索引。 */
    private String idempotentKey;

    /** 创建时间，毫秒。 */
    private Long createdAt;

    /** 更新时间，毫秒。 */
    private Long updatedAt;

    /** 数据版本号。 */
    private Integer version;
}
