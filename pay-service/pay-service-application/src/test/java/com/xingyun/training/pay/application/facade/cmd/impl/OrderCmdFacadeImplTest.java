package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 订单命令门面编排单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderCmdFacadeImplTest {

    private final OrderDomainFacade orderDomainFacade = mock(OrderDomainFacade.class);
    private final UserAbility userAbility = mock(UserAbility.class);
    private final ProductAbility productAbility = mock(ProductAbility.class);
    private final OrderCmdFacadeImpl facade = new OrderCmdFacadeImpl(orderDomainFacade, userAbility, productAbility);

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(1L, 100L, "BUYER", "测试买家"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void create_shouldCalculateAmountAndSnapshot() {
        when(userAbility.getBuyer(100L)).thenReturn(buyer(1));
        when(productAbility.getSku(1L)).thenReturn(sku(1L, "苹果", " 500g", 500L, 1));
        when(productAbility.getSku(2L)).thenReturn(sku(2L, "香蕉", " 1kg", 300L, 1));
        when(orderDomainFacade.createOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(itemRequest(1L, 2), itemRequest(2L, 3)));

        OrderResponse response = facade.create(request);

        assertEquals(1900L, response.getAmount());
        assertEquals(2, response.getItems().size());
        assertEquals("苹果 500g", response.getItems().get(0).getProductName());
        assertEquals(1000L, response.getItems().get(0).getAmount());
        assertEquals("香蕉 1kg", response.getItems().get(1).getProductName());
        assertEquals(900L, response.getItems().get(1).getAmount());
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderDomainFacade).createOrder(captor.capture());
        assertNotNull(captor.getValue().getOrderNo());
        assertEquals(100L, captor.getValue().getBuyerId());
        String orderNo = captor.getValue().getOrderNo();
        verify(productAbility).deductStock(eq(1L), eq(2), eq(orderNo + "-1"));
        verify(productAbility).deductStock(eq(2L), eq(3), eq(orderNo + "-2"));
    }

    @Test
    void create_shouldForbidDisabledBuyer() {
        when(userAbility.getBuyer(100L)).thenReturn(buyer(0));
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(itemRequest(1L, 2)));

        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        assertEquals(PayServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(productAbility, never()).deductStock(any(), anyInt(), anyString());
        verify(orderDomainFacade, never()).createOrder(any());
    }

    @Test
    void create_shouldForbidNonBuyer() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(itemRequest(1L, 2)));

        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        assertEquals(PayServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(userAbility, never()).getBuyer(any());
        verify(productAbility, never()).deductStock(any(), anyInt(), anyString());
    }

    @Test
    void create_shouldThrowStockNotEnoughAndRestoreDeducted() {
        when(userAbility.getBuyer(100L)).thenReturn(buyer(1));
        when(productAbility.getSku(1L)).thenReturn(sku(1L, "苹果", "", 500L, 1));
        when(productAbility.getSku(2L)).thenReturn(sku(2L, "香蕉", "", 300L, 1));
        doThrow(new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH))
                .when(productAbility).deductStock(eq(2L), eq(3), anyString());

        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(itemRequest(1L, 2), itemRequest(2L, 3)));

        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        assertEquals(PayServiceErrorCode.STOCK_NOT_ENOUGH.getCode(), ex.getCode());
        verify(productAbility).restoreStock(eq(1L), eq(2), anyString());
        verify(productAbility, never()).restoreStock(eq(2L), eq(3), anyString());
        verify(orderDomainFacade, never()).createOrder(any());
    }

    @Test
    void create_shouldThrowInternalErrorAndRestoreAllOnSaveFailure() {
        when(userAbility.getBuyer(100L)).thenReturn(buyer(1));
        when(productAbility.getSku(1L)).thenReturn(sku(1L, "苹果", "", 500L, 1));
        when(productAbility.getSku(2L)).thenReturn(sku(2L, "香蕉", "", 300L, 1));
        when(orderDomainFacade.createOrder(any())).thenThrow(new RuntimeException("db down"));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(itemRequest(1L, 2), itemRequest(2L, 3)));

        BizException ex = assertThrows(BizException.class, () -> facade.create(request));

        assertEquals(PayServiceErrorCode.INTERNAL_ERROR.getCode(), ex.getCode());
        verify(productAbility).restoreStock(eq(1L), eq(2), anyString());
        verify(productAbility).restoreStock(eq(2L), eq(3), anyString());
    }

    @Test
    void cancel_shouldCancelAndRestoreStock() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setBuyerId(100L);
        order.setStatus(OrderStatus.CREATED);
        OrderItem item = new OrderItem();
        item.setSkuId(1L);
        item.setQuantity(2);
        order.setItems(List.of(item));
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);
        when(orderDomainFacade.cancel("O001")).thenReturn(true);

        facade.cancel("O001");

        verify(orderDomainFacade).cancel("O001");
        verify(productAbility).restoreStock(eq(1L), eq(2), eq("O001-1"));
    }

    @Test
    void cancel_shouldForbidWhenNotOwner() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setBuyerId(999L);
        order.setStatus(OrderStatus.CREATED);
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);

        BizException ex = assertThrows(BizException.class, () -> facade.cancel("O001"));

        assertEquals(PayServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(orderDomainFacade, never()).cancel(anyString());
        verify(productAbility, never()).restoreStock(any(), anyInt(), anyString());
    }

    private static SkuInfo sku(Long skuId, String name, String spec, Long price, int status) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(skuId);
        sku.setProductName(name);
        sku.setSpec(spec);
        sku.setPrice(price);
        sku.setStatus(status);
        return sku;
    }

    private static BuyerInfo buyer(int status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(100L);
        buyer.setStatus(status);
        return buyer;
    }

    private static OrderItemRequest itemRequest(Long skuId, int quantity) {
        OrderItemRequest request = new OrderItemRequest();
        request.setSkuId(skuId);
        request.setQuantity(quantity);
        return request;
    }
}
