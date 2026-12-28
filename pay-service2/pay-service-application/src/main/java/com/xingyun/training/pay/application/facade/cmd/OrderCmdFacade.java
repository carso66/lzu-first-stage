package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;

/**
 * <p> @description 编排当前登录买家的订单写操作。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface OrderCmdFacade {

    /** 校验买家身份，按服务端价格生成订单和明细快照，并处理库存扣减。 */
    OrderResponse create(CreateOrderRequest request);

    /** 取消当前账号的待支付订单，处理关联支付单和库存回补。 */
    void cancel(String orderNo);
}
