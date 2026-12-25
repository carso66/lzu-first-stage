package com.xingyun.training.pay.application.facade.cmd.impl;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.support.LogCapture;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 下单用例编排单测：聚焦 §7.1 的调用顺序、前置校验短路、D08-B 日志与异常外抛。
 * 领域计价与状态规则由已有领域测试覆盖，这里不重复验证算法。
 */
class OrderCmdFacadeImplTest {

    private UserAbilityProvider userAbilityProvider;
    private ProductAbilityProvider productAbilityProvider;
    private UserAbility userAbility;
    private ProductAbility productAbility;
    private OrderDomainFacade orderDomainFacade;
    private OrderCmdFacadeImpl facade;

    @BeforeEach
    void setUp() {
        userAbilityProvider = mock(UserAbilityProvider.class);
        productAbilityProvider = mock(ProductAbilityProvider.class);
        userAbility = mock(UserAbility.class);
        productAbility = mock(ProductAbility.class);
        orderDomainFacade = mock(OrderDomainFacade.class);
        facade = new OrderCmdFacadeImpl(userAbilityProvider, productAbilityProvider, orderDomainFacade);
    }

    @Test
    void createValidatesBuyerAndSkuThenDeductsInOrderAndSavesSnapshot() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 100L, 300L));
        // 两个 SKU 属于同一商品，商品名称只能查询一次。
        when(productAbility.getProduct(100L)).thenReturn(product(100L, " 棉T "));
        when(productAbility.deductStock(10L, 2)).thenReturn(true);
        when(productAbility.deductStock(11L, 3)).thenReturn(true);
        when(orderDomainFacade.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setCreatedAt(123456789L);
            return order;
        });

        OrderResponse response = facade.create(request(item(10L, 2), item(11L, 3)));

        InOrder inOrder = inOrder(productAbility, orderDomainFacade);
        inOrder.verify(productAbility).getSku(10L);
        inOrder.verify(productAbility).getSku(11L);
        inOrder.verify(productAbility).getProduct(100L);
        inOrder.verify(productAbility).deductStock(10L, 2);
        inOrder.verify(productAbility).deductStock(11L, 3);
        inOrder.verify(orderDomainFacade).save(any(Order.class));
        verify(productAbility, times(1)).getProduct(100L);
        verifyNoMoreInteractions(productAbility);

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderDomainFacade).save(orderCaptor.capture());
        Order saved = orderCaptor.getValue();
        assertTrue(saved.getOrderNo().matches("ORD[0-9a-f]{32}"));
        assertEquals(7L, saved.getBuyerId());
        assertEquals(OrderStatus.CREATED, saved.getStatus());
        assertEquals(1900L, saved.getAmount());
        assertEquals(2, saved.getItems().size());
        assertEquals(" 棉T ", saved.getItems().get(0).getProductName());
        assertEquals(500L, saved.getItems().get(0).getPrice());
        assertEquals(2, saved.getItems().get(0).getQuantity());
        assertEquals(1000L, saved.getItems().get(0).getAmount());
        assertEquals(900L, saved.getItems().get(1).getAmount());

        assertEquals(saved.getOrderNo(), response.getOrderNo());
        assertEquals(7L, response.getBuyerId());
        assertEquals("CREATED", response.getStatus());
        assertEquals(1900L, response.getAmount());
        assertEquals(123456789L, response.getCreatedAt());
        assertEquals(2, response.getItems().size());
        assertEquals(" 棉T ", response.getItems().get(0).getProductName());
        assertEquals(500L, response.getItems().get(0).getPrice());
        assertEquals(2, response.getItems().get(0).getQuantity());
        assertEquals(1000L, response.getItems().get(0).getAmount());
    }

    @Test
    void createRejectsDisabledBuyerBeforeAnyProductCall() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 0));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(request(item(10L, 1))));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(productAbilityProvider, never()).getDefault();
        verifyNoInteractions(productAbilityProvider, productAbility, orderDomainFacade);
    }

    @Test
    void createRejectsInvalidSkuBeforeProductNameDeductOrSave() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 100L, 300L, 0, "ON"));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(request(item(10L, 1), item(11L, 1))));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        verify(productAbility).getSku(10L);
        verify(productAbility).getSku(11L);
        verify(productAbility, never()).getProduct(anyLong());
        verify(productAbility, never()).deductStock(anyLong(), anyInt());
        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void createRejectsDuplicateSkuBeforeDeductOrSave() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "棉T"));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(request(item(10L, 1), item(10L, 2))));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        verify(productAbility, times(2)).getSku(10L);
        verify(productAbility, times(1)).getProduct(100L);
        verify(productAbility, never()).deductStock(anyLong(), anyInt());
        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void createRejectsMalformedRequestsBeforeAnyRemoteCall() {
        CreateOrderRequest nullItem = request((OrderItemRequest) null);
        CreateOrderRequest invalidSku = request(item(0L, 1));
        CreateOrderRequest invalidQuantity = request(item(10L, 0));
        CreateOrderRequest nullItems = new CreateOrderRequest();

        assertParamError(() -> facade.create(null));
        assertParamError(() -> facade.create(nullItems));
        assertParamError(() -> facade.create(request()));
        assertParamError(() -> facade.create(nullItem));
        assertParamError(() -> facade.create(invalidSku));
        assertParamError(() -> facade.create(invalidQuantity));

        verifyNoInteractions(userAbilityProvider, productAbilityProvider,
                userAbility, productAbility, orderDomainFacade);
    }

    @Test
    void createLogsDeductedItemsAndRethrowsWhenLaterDeductFails() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 100L, 300L));
        when(productAbility.getSku(12L)).thenReturn(sku(12L, 101L, 100L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "棉T"));
        when(productAbility.getProduct(101L)).thenReturn(product(101L, "卫衣"));
        when(productAbility.deductStock(10L, 2)).thenReturn(true);
        BizException failure = new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        when(productAbility.deductStock(11L, 3)).thenThrow(failure);

        try (LogCapture logs = new LogCapture(OrderCmdFacadeImpl.class)) {
            BizException thrown = assertThrows(BizException.class,
                    () -> facade.create(request(item(10L, 2), item(11L, 3), item(12L, 1))));

            assertSame(failure, thrown);
            assertEquals(1, logs.events().size());
            ILoggingEvent event = logs.events().get(0);
            assertEquals(Level.ERROR, event.getLevel());
            String message = event.getFormattedMessage();
            assertTrue(message.matches("(?s).*orderNo=ORD[0-9a-f]{32}.*"));
            assertTrue(message.contains("deducted=[skuId=10:quantity=2]"));
            assertTrue(message.contains("failed(skuId=11, quantity=3)"));
            assertTrue(message.contains("BizException: 库存不足"));
            assertTrue(message.contains("不回补"));
            assertNotNull(event.getThrowableProxy());
            assertEquals(BizException.class.getName(), event.getThrowableProxy().getClassName());
        }

        verify(productAbility).deductStock(10L, 2);
        verify(productAbility).deductStock(11L, 3);
        verify(productAbility, never()).deductStock(12L, 1);
        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void createTreatsFalseDeductResultAsDependencyFailureAndDoesNotContinue() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "棉T"));
        when(productAbility.deductStock(10L, 1)).thenReturn(false);

        try (LogCapture logs = new LogCapture(OrderCmdFacadeImpl.class)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.create(request(item(10L, 1))));

            assertEquals(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), exception.getCode());
            assertEquals(1, logs.events().size());
            String message = logs.events().get(0).getFormattedMessage();
            assertTrue(message.contains("deducted=[]"));
            assertTrue(message.contains("failed(skuId=10, quantity=1)"));
            assertTrue(message.contains("BizException: 库存扣减失败"));
        }

        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void createLogsAllDeductedItemsAndRethrowsWhenSaveFails() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenReturn(buyer(7L, 1));
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 100L, 300L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "棉T"));
        when(productAbility.deductStock(10L, 1)).thenReturn(true);
        when(productAbility.deductStock(11L, 2)).thenReturn(true);
        IllegalStateException failure = new IllegalStateException("模拟订单落库失败");
        Order[] saved = new Order[1];
        when(orderDomainFacade.save(any(Order.class))).thenAnswer(invocation -> {
            saved[0] = invocation.getArgument(0);
            throw failure;
        });

        try (LogCapture logs = new LogCapture(OrderCmdFacadeImpl.class)) {
            IllegalStateException thrown = assertThrows(IllegalStateException.class,
                    () -> facade.create(request(item(10L, 1), item(11L, 2))));

            assertSame(failure, thrown);
            assertNotNull(saved[0]);
            assertEquals(1, logs.events().size());
            ILoggingEvent event = logs.events().get(0);
            assertEquals(Level.ERROR, event.getLevel());
            String message = event.getFormattedMessage();
            assertTrue(message.contains("orderNo=" + saved[0].getOrderNo()));
            assertTrue(message.contains("deducted=[skuId=10:quantity=1, skuId=11:quantity=2]"));
            assertTrue(message.contains("IllegalStateException: 模拟订单落库失败"));
            assertTrue(message.contains("回补"));
            assertEquals(IllegalStateException.class.getName(), event.getThrowableProxy().getClassName());
        }

        verify(productAbility).getSku(10L);
        verify(productAbility).getSku(11L);
        verify(productAbility).getProduct(100L);
        verify(productAbility).deductStock(10L, 1);
        verify(productAbility).deductStock(11L, 2);
        verifyNoMoreInteractions(productAbility);
    }

    @Test
    void createDeclaresTransactionRollbackForException() throws Exception {
        Method method = OrderCmdFacadeImpl.class.getMethod("create", CreateOrderRequest.class);
        Transactional transactional = method.getAnnotation(Transactional.class);

        assertNotNull(transactional);
        assertArrayEquals(new Class<?>[]{Exception.class}, transactional.rollbackFor());
    }

    private static void assertParamError(org.junit.jupiter.api.function.Executable executable) {
        BizException exception = assertThrows(BizException.class, executable);
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private static CreateOrderRequest request(OrderItemRequest... items) {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(Arrays.asList(items));
        return request;
    }

    private static OrderItemRequest item(long skuId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        return item;
    }

    private static BuyerInfo buyer(long buyerId, int status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setStatus(status);
        return buyer;
    }

    private static SkuInfo sku(long skuId, long productId, long price) {
        return sku(skuId, productId, price, 1, "ON");
    }

    private static SkuInfo sku(long skuId, long productId, long price, int status, String productStatus) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(skuId);
        sku.setProductId(productId);
        sku.setPrice(price);
        sku.setStatus(status);
        sku.setProductStatus(productStatus);
        return sku;
    }

    private static ProductInfo product(long productId, String name) {
        ProductInfo product = new ProductInfo();
        product.setProductId(productId);
        product.setName(name);
        return product;
    }
}
