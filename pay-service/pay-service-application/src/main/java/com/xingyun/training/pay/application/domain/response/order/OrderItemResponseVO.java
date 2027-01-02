package com.xingyun.training.pay.application.domain.response.order;

import lombok.Data;

/**
 * <p> @description 订单明细响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderItemResponseVO {
    private Long skuId;
    private String productName;
    private Long price;
    private Integer quantity;
    private Long amount;
}
