package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 订单聚合的读取、保存和条件更新门面。
 * <p>W3 本轮第 9 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Service
@RequiredArgsConstructor
public class OrderDomainFacadeImpl implements OrderDomainFacade {

    /** 交易库的订单仓储。 */
    private final OrderRepository orders;

    /**
     * {@inheritDoc}
     * <p>重点方法：把登录买家的 ID 和订单号一起交给仓储。假如 A 拿着 B 的订单号发起查询，
     * 仓储查不到归属匹配的记录。门面将这种情况和订单不存在统一转成 {@code ORDER_NOT_FOUND}，
     * 调用方只能得到 404。
     */
    @Override
    public Order getByOrderNo(Long buyerId, String orderNo) {
        return orders.findByBuyerIdAndOrderNo(buyerId, orderNo)
                .orElseThrow(() -> new BizException(ErrorCode.ORDER_NOT_FOUND));
    }

    /**
     * {@inheritDoc}
     * <p>买家 ID 始终用于限制查询范围，状态为 {@code null} 只表示省略状态筛选。
     */
    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
        return orders.page(buyerId, page, size, status);
    }

    /**
     * {@inheritDoc}
     * <p>仓储负责写入订单及明细。调用方须已开启写事务，使两张表的写入一起提交或回滚。
     */
    @Override
    public Order save(Order order) {
        return orders.save(order);
    }

    /**
     * {@inheritDoc}
     * <p>仓储在同一条 SQL 中检查旧状态并更新。返回 0 时由写编排决定后续处理，
     * 例如首次成功回调中订单更新未命中，Cmd 应抛出异常，让同一事务中前面执行的支付单更新一起回滚。
     */
    @Override
    public int markPaidIfCreated(String orderNo) {
        return orders.markPaidIfCreated(orderNo);
    }
}
