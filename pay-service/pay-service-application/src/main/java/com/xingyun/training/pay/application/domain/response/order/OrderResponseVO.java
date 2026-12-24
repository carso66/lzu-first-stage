package com.xingyun.training.pay.application.domain.response.order;

import lombok.Data;

import java.util.List;

/**
 * <p> @description 下单、详情与分页共用的订单响应。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class OrderResponseVO {
    /** 订单号 */
    private String orderNo;
    /** 买家 ID */
    private Long buyerId;
    /** 订单状态编码 */
    private String status;
    /** 订单总金额，单位为分 */
    private Long amount;
    /** 订单明细快照 */
    private List<OrderItemResponseVO> items;
    /** 创建时间，毫秒时间戳 */
    private Long createdAt;
}
