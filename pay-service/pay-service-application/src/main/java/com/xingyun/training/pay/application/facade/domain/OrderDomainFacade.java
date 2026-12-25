package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;

/**
 * 订单领域门面，供 Cmd 和 Query 操作订单聚合。
 * <p>W3 本轮第 4 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface OrderDomainFacade {

    /**
     * 按买家 ID 和订单号读取订单及明细。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param orderNo 订单号
     * @return 归属匹配的订单聚合
     * @throws com.xingyun.training.pay.common.exception.BizException 订单不存在或归属不匹配时，错误码为 {@code ORDER_NOT_FOUND}
     */
    Order getByOrderNo(Long buyerId, String orderNo);

    /**
     * 分页读取指定买家的订单聚合。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param status 订单状态，{@code null} 表示查询全部状态
     * @return 订单聚合分页，无数据时返回空分页
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status);

    /**
     * 保存新订单及全部明细。
     *
     * @param order 待保存的订单聚合
     * @return 已保存的订单聚合
     */
    Order save(Order order);

    /**
     * 仅将 {@code CREATED} 订单更新为 {@code PAID}。
     *
     * @param orderNo 订单号
     * @return {@code 1} 表示更新成功，{@code 0} 表示条件未命中
     */
    int markPaidIfCreated(String orderNo);
}
