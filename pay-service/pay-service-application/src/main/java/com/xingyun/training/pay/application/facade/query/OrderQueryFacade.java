package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.domain.request.order.OrderDetailRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderPageRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.api.PageResult;

/**
 * 订单读用例定义；只读取 Pay 保存的成交快照，不回查商品实时价格。
 * 实现时从 UserContext 校验 BUYER、accountId 与业务 userId，并检查资源归属。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public interface OrderQueryFacade {

    /**
     * 查询本人订单及其明细，资源不存在或越权时明确拒绝。
     *
     * @param request 订单定位参数
     * @return 订单及成交快照
     */
    OrderResponse detail(OrderDetailRequest request);

    /**
     * 仅按当前登录买家分页查询；无数据返回空列表。
     *
     * @param request 分页及可选状态
     * @return 当前买家的订单页
     */
    PageResult<OrderResponse> page(OrderPageRequest request);
}
