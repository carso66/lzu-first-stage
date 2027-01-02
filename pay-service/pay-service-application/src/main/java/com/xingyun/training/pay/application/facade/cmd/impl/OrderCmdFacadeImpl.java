package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.converter.OrderConverter;
import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.common.util.BizNoGenerator;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 订单命令门面实现：下单与取消的跨服务编排。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Slf4j
@Service
public class OrderCmdFacadeImpl implements OrderCmdFacade {

    private static final String BUYER_ROLE = "BUYER";

    private final OrderDomainFacade orderDomainFacade;
    private final UserAbility userAbility;
    private final ProductAbility productAbility;

    public OrderCmdFacadeImpl(OrderDomainFacade orderDomainFacade,
                              UserAbility userAbility,
                              ProductAbility productAbility) {
        this.orderDomainFacade = orderDomainFacade;
        this.userAbility = userAbility;
        this.productAbility = productAbility;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderResponse create(CreateOrderRequest request) {
        LoginUser loginUser = requireBuyer();
        Long buyerId = loginUser.getUserId();
        BuyerInfo buyer = userAbility.getBuyer(buyerId);
        if (buyer == null || buyer.getStatus() == null || buyer.getStatus() != 1) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        String orderNo = BizNoGenerator.orderNo();
        List<OrderItem> items = buildItems(orderNo, request.getItems());
        List<OrderItem> deductedItems = deductStock(orderNo, items);
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(OrderDomainService.calcOrderAmount(items));
        order.setItems(items);
        Order saved;
        try {
            saved = orderDomainFacade.createOrder(order);
        } catch (RuntimeException e) {
            log.error("下单落库失败，回补已扣库存，orderNo={}", orderNo, e);
            restoreStockQuietly(orderNo, deductedItems);
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        return OrderConverter.INSTANCE.toResponse(saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String orderNo) {
        Order order = orderDomainFacade.getOrder(orderNo);
        assertOwner(order);
        orderDomainFacade.cancel(orderNo);
        for (OrderItem item : order.getItems()) {
            productAbility.restoreStock(item.getSkuId(), item.getQuantity(), deductRequestId(orderNo, item.getSkuId()));
        }
    }

    private LoginUser requireBuyer() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !BUYER_ROLE.equals(loginUser.getRole())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        return loginUser;
    }

    private List<OrderItem> buildItems(String orderNo, List<OrderItemRequest> requests) {
        List<OrderItem> items = new ArrayList<>();
        for (OrderItemRequest request : requests) {
            SkuInfo sku = productAbility.getSku(request.getSkuId());
            if (sku == null || sku.getStatus() == null || sku.getStatus() != 1) {
                throw new BizException(PayServiceErrorCode.NOT_FOUND);
            }
            OrderItem item = new OrderItem();
            item.setOrderNo(orderNo);
            item.setSkuId(sku.getSkuId());
            item.setProductName(sku.getProductName() + (sku.getSpec() == null ? "" : sku.getSpec()));
            item.setPrice(sku.getPrice());
            item.setQuantity(request.getQuantity());
            item.setAmount(OrderDomainService.calcItemAmount(sku.getPrice(), request.getQuantity()));
            items.add(item);
        }
        return items;
    }

    private List<OrderItem> deductStock(String orderNo, List<OrderItem> items) {
        List<OrderItem> deductedItems = new ArrayList<>();
        for (OrderItem item : items) {
            try {
                productAbility.deductStock(item.getSkuId(), item.getQuantity(), deductRequestId(orderNo, item.getSkuId()));
                deductedItems.add(item);
            } catch (BizException e) {
                restoreStockQuietly(orderNo, deductedItems);
                throw e;
            }
        }
        return deductedItems;
    }

    private void restoreStockQuietly(String orderNo, List<OrderItem> deductedItems) {
        for (OrderItem item : deductedItems) {
            try {
                productAbility.restoreStock(item.getSkuId(), item.getQuantity(), deductRequestId(orderNo, item.getSkuId()));
            } catch (RuntimeException e) {
                log.error("回补库存失败，skuId={}，quantity={}，orderNo={}", item.getSkuId(), item.getQuantity(), orderNo, e);
            }
        }
    }

    private void assertOwner(Order order) {
        LoginUser loginUser = requireBuyer();
        if (order.getBuyerId() == null || !order.getBuyerId().equals(loginUser.getUserId())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
    }

    private static String deductRequestId(String orderNo, Long skuId) {
        return orderNo + "-" + skuId;
    }
}
