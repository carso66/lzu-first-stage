package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.converter.OrderConverter;
import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 编排买家下单、取消、库存扣减和事务外补偿。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCmdFacadeImpl implements OrderCmdFacade {

    private static final String DEDUCT_FAILED = "DEDUCT_FAILED";
    private static final String ORDER_SAVE_FAILED = "ORDER_SAVE_FAILED";
    private static final String ORDER_CANCELLED = "ORDER_CANCELLED";

    private final OrderDomainFacade orderDomainFacade;
    private final PaymentDomainFacade paymentDomainFacade;
    private final UserAbilityProvider userAbilityProvider;
    private final ProductAbilityProvider productAbilityProvider;
    private final TransactionTemplate transactionTemplate;

    /** 预校验并扣减库存，在本地事务中保存订单及快照。 */
    @Override
    @Transactional(propagation = Propagation.NEVER)
    public OrderResponse create(CreateOrderRequest request) {
        UserContext context = UserContextHolder.requireBuyer();
        List<OrderItemRequest> items = requireMergedItems(request);
        BuyerInfo buyer = userAbilityProvider.getDefault().getBuyerInfo(context.getUserId(), context.getAccountId());
        OrderDomainService.assertBuyerCanOrder(context.getAccountId(), context.getUserId(), buyer);

        Map<Long, SkuInfo> skus = orderDomainFacade.getSkus(items.stream().map(OrderItemRequest::getSkuId).toList());
        List<OrderItem> snapshots = items.stream()
                .map(item -> OrderDomainService.createItem(skus.get(item.getSkuId()), item.getQuantity()))
                .toList();
        String orderNo = TradeNumberGenerator.nextOrderNo();
        Order order = OrderDomainService.create(orderNo, buyer, snapshots);

        ProductAbility product = productAbilityProvider.getDefault();
        List<OrderItem> deducted = new ArrayList<>();
        for (OrderItem item : snapshots) {
            try {
                product.deductStock(item.getSkuId(), item.getQuantity(), orderNo + "_" + item.getSkuId());
                deducted.add(item);
            } catch (RuntimeException failure) {
                logUnconfirmedDeduct(orderNo, item, failure);
                restoreStock(product, orderNo, DEDUCT_FAILED, deducted);
                throw failure;
            }
        }

        Order saved;
        try {
            saved = transactionTemplate.execute(status -> {
                // 仅调试“扣库存后落单异常补偿”时取消下一行注释，调试结束后恢复注释。
                // if (true) throw new IllegalStateException("DEBUG：库存已扣减，模拟落单失败");
                return orderDomainFacade.save(order);
            });
        } catch (RuntimeException failure) {
            restoreStock(product, orderNo, ORDER_SAVE_FAILED, deducted);
            throw failure;
        }
        return OrderConverter.INSTANCE.toResponse(saved);
    }

    /** 在本地事务中取消订单，提交后按原成交清单回补库存。 */
    @Override
    @Transactional(propagation = Propagation.NEVER)
    public void cancel(String orderNo) {
        Long accountId = UserContextHolder.requireBuyer().getAccountId();
        if (orderNo == null || orderNo.isBlank()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        List<OrderItem> items = transactionTemplate.execute(status -> cancelOrder(orderNo, accountId));
        try {
            ProductAbility product = productAbilityProvider.getDefault();
            if (restoreStock(product, orderNo, ORDER_CANCELLED, items)) {
                transactionTemplate.executeWithoutResult(status -> orderDomainFacade.markStockRestored(orderNo, accountId));
            }
        } catch (RuntimeException failure) {
            log.error("取消订单后处理库存回补状态失败，orderNo={}，scene={}", orderNo, ORDER_CANCELLED, failure);
        }
    }

    private List<OrderItem> cancelOrder(String orderNo, Long accountId) {
        Order order = orderDomainFacade.lockByOrderNoAndAccountId(orderNo, accountId);
        OrderDomainService.assertCreated(order);
        paymentDomainFacade.findByOrderNoForUpdate(orderNo).ifPresent(payment -> failPendingPayment(orderNo, payment));
        List<OrderItem> items = orderDomainFacade.getByOrderNoAndAccountId(orderNo, accountId).getItems();
        orderDomainFacade.cancel(order);
        return items;
    }

    private void failPendingPayment(String orderNo, Payment payment) {
        PaymentStatusEnum status = payment.getPaymentInfo().getStatus();
        if (status == PaymentStatusEnum.INIT) {
            paymentDomainFacade.markFailed(payment);
        } else if (status != PaymentStatusEnum.FAILED) {
            log.error("待支付订单关联了非法支付状态，orderNo={}，status={}", orderNo, status);
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }

    private boolean restoreStock(ProductAbility product, String orderNo, String scene, List<OrderItem> items) {
        boolean allRestored = true;
        for (OrderItem item : items) {
            try {
                product.restoreStock(item.getSkuId(), item.getQuantity(), orderNo + "_" + item.getSkuId());
            } catch (RuntimeException failure) {
                allRestored = false;
                log.error("库存回补失败，需人工核查，orderNo={}，scene={}，skuId={}，quantity={}",
                        orderNo, scene, item.getSkuId(), item.getQuantity(), failure);
            }
        }
        return allRestored;
    }

    private void logUnconfirmedDeduct(String orderNo, OrderItem item, RuntimeException failure) {
        if (failure instanceof BizException exception && exception.getErrorCode() == PayServiceErrorCode.STOCK_NOT_ENOUGH) {
            return;
        }
        log.error("库存扣减结果未确认，需人工核查，orderNo={}，scene={}，skuId={}，quantity={}",
                orderNo, DEDUCT_FAILED, item.getSkuId(), item.getQuantity(), failure);
    }

    /** 校验明细并按 SKU 合并数量，保留首次出现顺序，不修改调用方请求。 */
    private List<OrderItemRequest> requireMergedItems(CreateOrderRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        Map<Long, OrderItemRequest> mergedItems = new LinkedHashMap<>();
        for (OrderItemRequest item : request.getItems()) {
            if (item == null || item.getSkuId() == null || item.getSkuId() <= 0
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
            OrderItemRequest merged = mergedItems.computeIfAbsent(item.getSkuId(), skuId -> {
                OrderItemRequest line = new OrderItemRequest();
                line.setSkuId(skuId);
                line.setQuantity(0);
                return line;
            });
            try {
                merged.setQuantity(Math.addExact(merged.getQuantity(), item.getQuantity()));
            } catch (ArithmeticException exception) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
        }
        return List.copyOf(mergedItems.values());
    }
}
