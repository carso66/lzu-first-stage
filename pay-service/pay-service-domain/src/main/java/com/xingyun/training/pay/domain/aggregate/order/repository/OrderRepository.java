package com.xingyun.training.pay.domain.aggregate.order.repository;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

import java.util.Optional;

/**
 * <p> @description 订单仓储契约，负责订单与明细快照的新增、查询和条件更新。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface OrderRepository {

    /** 按订单号查询订单及明细，无匹配时返回 Optional.empty()。 */
    Optional<Order> findByOrderNo(String orderNo);

    /** 按订单号和账号查询订单及明细，无匹配时返回 Optional.empty()。 */
    Optional<Order> findByOrderNoAndAccountId(String orderNo, Long accountId);

    /** 在调用方事务内按订单号和账号锁定主记录，无匹配时返回 Optional.empty()。 */
    Optional<Order> findByOrderNoAndAccountIdForUpdate(String orderNo, Long accountId);

    /** 在模拟回调事务内按订单号锁定主记录，无匹配时返回 Optional.empty()。 */
    Optional<Order> findByOrderNoForUpdate(String orderNo);

    /** 按账号及可选状态分页，按创建时间和主键倒序，批量回填明细，空页返回空列表。 */
    PageResult<Order> page(Long accountId, int page, int size, OrderStatusEnum status);

    /** 仅新增订单及全部明细，回填自增主键，由调用方保证本地事务。 */
    Order save(Order order);

    /** 按订单号及 CREATED 条件更新为 PAID，更新毫秒时间，返回实际影响行数。 */
    int markPaid(String orderNo, Long updatedAt);

    /** 按订单号、账号及 CREATED 条件更新为 CANCELLED，同时将回补置 PENDING，返回影响行数。 */
    int cancel(String orderNo, Long accountId, Long updatedAt);

    /** 按订单号、账号及 CANCELLED、PENDING 条件将回补置 SUCCESS，返回影响行数。 */
    int markStockRestored(String orderNo, Long accountId, Long updatedAt);
}
