package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderInfo;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

/**
 * <p> @description 订单领域门面，提供商品资料查询、订单持久化及条件状态流转。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class OrderDomainFacadeImpl implements OrderDomainFacade {

    private final OrderRepository orderRepository;
    private final ProductAbilityProvider productAbilityProvider;

    /** 获取下单需要的规格和商品资料，由商品能力复用同商品查询。 */
    @Override
    public Map<Long, SkuInfo> getSkus(Collection<Long> skuIds) {
        return productAbilityProvider.getDefault().getSkus(skuIds);
    }

    /** 保存订单及全部成交快照。 */
    @Override
    public Order save(Order order) {
        return orderRepository.save(order);
    }

    /** 读取当前账号的订单和成交快照。 */
    @Override
    public Order getByOrderNoAndAccountId(String orderNo, Long accountId) {
        return orderRepository.findByOrderNoAndAccountId(orderNo, accountId)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.ORDER_NOT_FOUND));
    }

    /** 在调用方事务内锁定当前账号的订单主记录。 */
    @Override
    public Order lockByOrderNoAndAccountId(String orderNo, Long accountId) {
        return orderRepository.findByOrderNoAndAccountIdForUpdate(orderNo, accountId)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.ORDER_NOT_FOUND));
    }

    /** 在回调事务内按订单号锁定主记录。 */
    @Override
    public Order lockByOrderNo(String orderNo) {
        return orderRepository.findByOrderNoForUpdate(orderNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.ORDER_NOT_FOUND));
    }

    /** 查询当前账号的订单分页，由仓储统一回填成交快照。 */
    @Override
    public PageResult<Order> page(Long accountId, int page, int size, OrderStatusEnum status) {
        if (page < 1 || size < 1) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        return orderRepository.page(accountId, page, size, status);
    }

    /** 将已锁定的订单从待支付更新为已支付。 */
    @Override
    public void markPaid(Order order) {
        OrderDomainService.assertCreated(order);
        long updatedAt = System.currentTimeMillis();
        requireUpdated(orderRepository.markPaid(order.getOrderInfo().getOrderNo(), updatedAt));
        OrderDomainService.markPaid(order);
        order.setUpdatedAt(updatedAt);
    }

    /** 取消已锁定的待支付订单，并将库存回补状态置为待确认。 */
    @Override
    public void cancel(Order order) {
        OrderDomainService.assertCreated(order);
        OrderInfo info = order.getOrderInfo();
        long updatedAt = System.currentTimeMillis();
        requireUpdated(orderRepository.cancel(info.getOrderNo(), info.getAccountId(), updatedAt));
        OrderDomainService.cancel(order);
        order.setUpdatedAt(updatedAt);
    }

    /** 确认已取消订单的库存回补状态。 */
    @Override
    public void markStockRestored(String orderNo, Long accountId) {
        requireUpdated(orderRepository.markStockRestored(orderNo, accountId, System.currentTimeMillis()));
    }

    private void requireUpdated(int affectedRows) {
        if (affectedRows != 1) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }
}
