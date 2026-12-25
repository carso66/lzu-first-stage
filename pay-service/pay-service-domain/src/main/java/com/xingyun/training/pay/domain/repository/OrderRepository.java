package com.xingyun.training.pay.domain.repository;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;

import java.util.Optional;

/**
 * 订单聚合的持久化契约。
 * <p>W3 本轮第 5 步补充订单归属查询和条件更新。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
public interface OrderRepository {
    /**
     * 按买家 ID 和订单号读取订单及明细快照。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param orderNo 订单号
     * @return 本人的订单，订单不存在或归属不匹配时返回空
     */
    Optional<Order> findByBuyerIdAndOrderNo(Long buyerId, String orderNo);

    /**
     * 按指定买家分页查询订单。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param status 订单状态，{@code null} 表示查询全部状态
     * @return 订单分页，无数据时返回空分页
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status);

    /**
     * 新增订单及其全部明细，回填生成的主键。
     * <p>调用方须在同一个写事务内保存主单和明细。
     *
     * @param order 待保存的订单聚合
     * @return 已保存的订单聚合
     */
    Order save(Order order);

    /**
     * 按订单号原子更新状态，只允许从 {@code CREATED} 更新为 {@code PAID}。
     *
     * @param orderNo 已验证归属的订单号
     * @return {@code 1} 表示更新成功，{@code 0} 表示条件未命中
     */
    int markPaidIfCreated(String orderNo);
}
