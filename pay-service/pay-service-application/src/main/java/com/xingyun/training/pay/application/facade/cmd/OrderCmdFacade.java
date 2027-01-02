package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;

/**
 * <p> @description 订单命令门面：下单与取消的跨服务编排入口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface OrderCmdFacade {

    OrderResponse create(CreateOrderRequest request);

    void cancel(String orderNo);
}
