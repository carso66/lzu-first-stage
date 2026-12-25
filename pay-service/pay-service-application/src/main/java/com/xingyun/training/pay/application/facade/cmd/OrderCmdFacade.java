package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;

/**
 * 订单写用例，由对外门面传入已解析的买家身份。
 * <p>W3 本轮第 3 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface OrderCmdFacade {

    /**
     * 创建待支付订单，以可信登录身份确认买家。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param request 要购买的 SKU 和数量
     * @return 包含服务端计价结果和成交明细快照的订单响应
     */
    OrderResponse create(Long buyerId, CreateOrderRequest request);
}
