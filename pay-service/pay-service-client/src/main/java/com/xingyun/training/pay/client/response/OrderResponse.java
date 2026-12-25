package com.xingyun.training.pay.client.response;

import lombok.Data;

import java.util.List;

/**
 * 订单详情 / 下单结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderResponse {
    /** 订单号，全局唯一。 */
    private String orderNo;

    /** 所属买家编号。 */
    private Long buyerId;

    /** 订单状态：CREATED（待支付）、PAID（已支付）、CANCELLED（已取消，选修）。 */
    private String status;

    /** 订单总额 = 所有明细 amount 之和，单位：分。 */
    private Long amount;

    /** 商品明细快照列表。 */
    private List<OrderItemResponse> items;

    /** 创建时间，epoch 毫秒。 */
    private Long createdAt;
}
