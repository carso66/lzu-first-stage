package com.xingyun.training.pay.domain.aggregate.order.entity;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;

import lombok.Data;

/**
 * <p> @description 订单信息实体，承载订单归属、金额与状态。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class OrderInfo {

    /** 业务订单号 */
    private String orderNo;
    /** 归属登录账号 ID */
    private Long accountId;
    /** 真实买家 ID */
    private Long buyerId;
    /** 订单状态 */
    private OrderStatusEnum status;
    /** 订单总金额，单位分 */
    private Long amount;
    /** 库存回补进度 */
    private StockRestoreStatusEnum stockRestoreStatus;
}
