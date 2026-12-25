package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 订单主表的持久化对象。
 * <p>W3 本轮第 5 步新增，对应 {@code orders}。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Data
@TableName("orders")
public class OrderPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单号，唯一。 */
    private String orderNo;

    /** 订单所属买家的 ID。 */
    private Long buyerId;

    /** 订单状态名称。 */
    private String status;

    /** 订单总额，单位为分。 */
    private Long amount;

    /** 创建时间戳，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间戳，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
