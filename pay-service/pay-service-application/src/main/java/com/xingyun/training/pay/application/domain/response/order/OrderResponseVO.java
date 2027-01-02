package com.xingyun.training.pay.application.domain.response.order;

import lombok.Data;

import java.util.List;

/**
 * <p> @description 订单响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderResponseVO {
    private String orderNo;
    private Long buyerId;
    private String status;
    private Long amount;
    private List<OrderItemResponseVO> items;
    private Long createdAt;
}
