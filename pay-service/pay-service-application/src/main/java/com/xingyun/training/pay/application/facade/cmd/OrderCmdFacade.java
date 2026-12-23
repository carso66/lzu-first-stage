package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.response.OrderResponse;

/** 订单写用例的应用层编排入口（同进程调用，不是 HTTP/Feign 契约）。 */
public interface OrderCmdFacade {

    /**
     * 创建订单，返回 status=CREATED 的订单。
     * 先校验当前买家，再查询商品、校验并计价生成快照；全部通过后才逐项扣库存、落单。
     * 已扣库存后失败不回补，记录 ERROR 后抛出；实现类需声明本地事务。
     * 错误码与流程见 §7.1（如 PARAM_ERROR 400、STOCK_NOT_ENOUGH 5102）。
     */
    OrderResponse create(CreateOrderRequest request);
}
