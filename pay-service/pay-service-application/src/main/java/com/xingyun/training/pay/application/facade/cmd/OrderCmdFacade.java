package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.CancelOrderRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;

/**
 * 订单写用例定义；下单事务、远程扣减及补偿由后续实现编排。
 * 实现时从 UserContext 校验 BUYER、accountId 与业务 userId，并检查资源归属。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public interface OrderCmdFacade {

    /**
     * 服务端计价并保存订单快照；合并重复 SKU，检查数量和金额溢出。
     *
     * @param request 购买清单
     * @return 新建的 CREATED 订单
     */
    OrderResponse create(CreateOrderRequest request);

    /**
     * 选修入口：仅取消本人 CREATED 订单，并处理库存回补。
     *
     * @param request 订单定位参数
     */
    void cancel(CancelOrderRequest request);
}
