package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证下单与取消的事务、计价及库存补偿编排。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class OrderCmdFacadeImplTest {

    private static final long ACCOUNT_ID = 100L;
    private static final long BUYER_ID = 23L;
    private static final String ORDER_NO = "ORD-TEST";

    @Mock
    private OrderDomainFacade orders;
    @Mock
    private PaymentDomainFacade payments;
    @Mock
    private UserAbilityProvider userProvider;
    @Mock
    private ProductAbilityProvider productProvider;
    @Mock
    private UserAbility user;
    @Mock
    private ProductAbility product;
    @Mock
    private PlatformTransactionManager transactions;
    private OrderCmdFacadeImpl facade;

    @BeforeEach
    void setUp() {
        UserContextHolder.set(new UserContext(ACCOUNT_ID, BUYER_ID, "BUYER", "买家"));
        facade = new OrderCmdFacadeImpl(orders, payments, userProvider, productProvider,
                new TransactionTemplate(transactions));
    }

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void deductsInRequestOrderBeforeSavingServerPricedOrder() {
        // Arrange
        prepareBuyer(1);
        prepareSkus(11L, 12L);
        CreateOrderRequest request = request(line(11L, 2), line(12L, 1));
        SimpleTransactionStatus transaction = beginTransaction();
        when(orders.save(any())).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setCreatedAt(123L);
            return order;
        });

        // Act
        OrderResponse response = facade.create(request);

        // Assert
        assertTrue(response.getOrderNo().matches("ORD[0-9a-f]{32}"));
        assertEquals(BUYER_ID, response.getBuyerId());
        assertEquals(4500L, response.getAmount());
        assertEquals("CREATED", response.getStatus());
        assertEquals(123L, response.getCreatedAt());
        assertEquals(List.of(2000L, 2500L), response.getItems().stream().map(item -> item.getAmount()).toList());
        InOrder calls = inOrder(product, transactions, orders);
        calls.verify(product).deductStock(11L, 2, response.getOrderNo() + "_11");
        calls.verify(product).deductStock(12L, 1, response.getOrderNo() + "_12");
        calls.verify(transactions).getTransaction(any(TransactionDefinition.class));
        calls.verify(orders).save(any(Order.class));
        calls.verify(transactions).commit(transaction);
        verify(product, never()).restoreStock(anyLong(), anyInt(), anyString());
    }

    @Test
    void mergesRepeatedSkusBeforePricingAndDeductionWithoutChangingRequest() {
        prepareBuyer(1);
        prepareSkus(11L, 12L);
        beginTransaction();
        when(orders.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CreateOrderRequest request = request(line(11L, 1), line(12L, 1), line(11L, 2));

        OrderResponse response = facade.create(request);

        assertEquals(5500L, response.getAmount());
        assertEquals(List.of(11L, 12L), response.getItems().stream().map(item -> item.getSkuId()).toList());
        assertEquals(List.of(3, 1), response.getItems().stream().map(item -> item.getQuantity()).toList());
        assertEquals(List.of(1, 1, 2), request.getItems().stream().map(OrderItemRequest::getQuantity).toList());
        verify(orders).getSkus(List.of(11L, 12L));
        verify(product).deductStock(11L, 3, response.getOrderNo() + "_11");
        verify(product).deductStock(12L, 1, response.getOrderNo() + "_12");
    }

    @Test
    void rejectsCombinedQuantityAboveStockBeforeAnyDeduction() {
        prepareBuyer(1);
        when(orders.getSkus(List.of(11L))).thenReturn(Map.of(11L, sku(11L, 1000L)));

        BizException error = assertThrows(BizException.class,
                () -> facade.create(request(line(11L, 3), line(11L, 2))));

        assertEquals(PayServiceErrorCode.STOCK_NOT_ENOUGH, error.getErrorCode());
        verifyNoInteractions(productProvider, product, transactions);
        verify(orders, never()).save(any());
    }

    @Test
    void rejectsMergedQuantityOverflowBeforeCallingUpstream() {
        BizException error = assertThrows(BizException.class,
                () -> facade.create(request(line(11L, Integer.MAX_VALUE), line(11L, 1))));

        assertEquals(PayServiceErrorCode.PARAM_ERROR, error.getErrorCode());
        verifyNoInteractions(userProvider, productProvider, orders, transactions);
    }

    @Test
    void blocksDisabledBuyerBeforeAnyProductOrDatabaseCall() {
        // Arrange
        prepareBuyer(0);
        CreateOrderRequest request = request(line(11L, 1));

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertEquals(PayServiceErrorCode.FORBIDDEN, error.getErrorCode());
        verify(user).getBuyerInfo(BUYER_ID, ACCOUNT_ID);
        verifyNoInteractions(orders, payments, productProvider, transactions);
    }

    @Test
    void validatesAllPricesAndStockBeforeDeductingTheFirstItem() {
        // Arrange
        prepareBuyer(1);
        SkuInfo unavailable = sku(12L, 2500L);
        unavailable.setStock(0);
        when(orders.getSkus(List.of(11L, 12L))).thenReturn(Map.of(11L, sku(11L, 1000L), 12L, unavailable));
        CreateOrderRequest request = request(line(11L, 1), line(12L, 1));

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertEquals(PayServiceErrorCode.STOCK_NOT_ENOUGH, error.getErrorCode());
        verify(orders, never()).save(any());
        verifyNoInteractions(productProvider, transactions);
    }

    @Test
    void compensatesConfirmedItemsOnlyAndPreservesOriginalDeductFailure() {
        // Arrange
        prepareBuyer(1);
        when(productProvider.getDefault()).thenReturn(product);
        when(orders.getSkus(List.of(11L, 12L, 13L, 14L))).thenReturn(Map.of(
                11L, sku(11L, 1000L), 12L, sku(12L, 2500L), 13L, sku(13L, 1500L), 14L, sku(14L, 2500L)));
        BizException deductFailure = new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        doAnswer(invocation -> {
            if (Long.valueOf(13L).equals(invocation.getArgument(0))) {
                throw deductFailure;
            }
            return null;
        }).when(product).deductStock(anyLong(), anyInt(), anyString());
        doAnswer(invocation -> {
            if (Long.valueOf(11L).equals(invocation.getArgument(0))) {
                throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
            }
            return null;
        }).when(product).restoreStock(anyLong(), anyInt(), anyString());
        CreateOrderRequest request = request(line(11L, 2), line(12L, 1), line(13L, 1), line(14L, 1));

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertSame(deductFailure, error);
        InOrder calls = inOrder(product);
        calls.verify(product).deductStock(eq(11L), eq(2), anyString());
        calls.verify(product).deductStock(eq(12L), eq(1), anyString());
        calls.verify(product).deductStock(eq(13L), eq(1), anyString());
        calls.verify(product).restoreStock(eq(11L), eq(2), anyString());
        calls.verify(product).restoreStock(eq(12L), eq(1), anyString());
        verify(product, never()).deductStock(eq(14L), eq(1), anyString());
        verify(product, never()).restoreStock(eq(13L), eq(1), anyString());
        verify(product, never()).restoreStock(eq(14L), eq(1), anyString());
        verify(orders, never()).save(any());
        verifyNoInteractions(transactions);
    }

    @Test
    void rollsBackBeforeRestoringStockAfterOrderSaveFailure() {
        // Arrange
        prepareBuyer(1);
        prepareSkus(11L, 12L);
        SimpleTransactionStatus transaction = beginTransaction();
        BizException writeFailure = new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        when(orders.save(any())).thenThrow(writeFailure);
        CreateOrderRequest request = request(line(11L, 2), line(12L, 1));

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertSame(writeFailure, error);
        InOrder calls = inOrder(transactions, product);
        calls.verify(transactions).rollback(transaction);
        calls.verify(product).restoreStock(eq(11L), eq(2), anyString());
        calls.verify(product).restoreStock(eq(12L), eq(1), anyString());
        verify(transactions, never()).commit(any());
    }

    @Test
    void restoresAfterCancellationCommitThenConfirmsInSecondTransaction() {
        // Arrange
        Order order = cancellableOrder();
        Payment payment = new Payment();
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.INIT);
        when(payments.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.of(payment));
        when(productProvider.getDefault()).thenReturn(product);
        SimpleTransactionStatus cancellation = new SimpleTransactionStatus();
        SimpleTransactionStatus confirmation = new SimpleTransactionStatus();
        when(transactions.getTransaction(any(TransactionDefinition.class))).thenReturn(cancellation, confirmation);

        // Act
        facade.cancel(ORDER_NO);

        // Assert
        InOrder calls = inOrder(orders, payments, product, transactions);
        calls.verify(orders).lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
        calls.verify(payments).findByOrderNoForUpdate(ORDER_NO);
        calls.verify(payments).markFailed(payment);
        calls.verify(orders).cancel(order);
        calls.verify(transactions).commit(cancellation);
        calls.verify(product).restoreStock(11L, 2, ORDER_NO + "_11");
        calls.verify(product).restoreStock(12L, 1, ORDER_NO + "_12");
        calls.verify(transactions).getTransaction(any(TransactionDefinition.class));
        calls.verify(orders).markStockRestored(ORDER_NO, ACCOUNT_ID);
        calls.verify(transactions).commit(confirmation);
    }

    @Test
    void leavesRestorationPendingIfOneItemFails() {
        // Arrange
        Order order = cancellableOrder();
        when(payments.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.empty());
        when(productProvider.getDefault()).thenReturn(product);
        doThrow(new BizException(PayServiceErrorCode.INTERNAL_ERROR)).when(product).restoreStock(eq(11L), eq(2), anyString());
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        facade.cancel(ORDER_NO);

        // Assert
        InOrder calls = inOrder(orders, transactions, product);
        calls.verify(orders).cancel(order);
        calls.verify(transactions).commit(transaction);
        calls.verify(product).restoreStock(11L, 2, ORDER_NO + "_11");
        calls.verify(product).restoreStock(12L, 1, ORDER_NO + "_12");
        verify(orders, never()).markStockRestored(ORDER_NO, ACCOUNT_ID);
    }

    @Test
    void rejectsPaidCancellationBeforeTouchingPaymentOrStock() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order);
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.cancel(ORDER_NO));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, error.getErrorCode());
        verify(transactions).rollback(transaction);
        verify(orders, never()).cancel(any());
        verifyNoInteractions(payments, productProvider);
    }

    private SimpleTransactionStatus beginTransaction() {
        SimpleTransactionStatus status = new SimpleTransactionStatus();
        when(transactions.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        return status;
    }

    private void prepareBuyer(int status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setAccountId(ACCOUNT_ID);
        buyer.setBuyerId(BUYER_ID);
        buyer.setStatus(status);
        buyer.setAccountStatus(1);
        when(userProvider.getDefault()).thenReturn(user);
        when(user.getBuyerInfo(BUYER_ID, ACCOUNT_ID)).thenReturn(buyer);
    }

    private void prepareSkus(long first, long second) {
        when(productProvider.getDefault()).thenReturn(product);
        when(orders.getSkus(List.of(first, second))).thenReturn(Map.of(first, sku(first, 1000L), second, sku(second, 2500L)));
    }

    private SkuInfo sku(long id, long price) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(id);
        sku.setProductName("商品 " + id);
        sku.setPrice(price);
        sku.setStock(4);
        sku.setStatus(1);
        sku.setProductStatus(SkuInfo.PRODUCT_ON_SHELF);
        return sku;
    }

    private CreateOrderRequest request(OrderItemRequest... items) {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(List.of(items));
        return request;
    }

    private OrderItemRequest line(long skuId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        return item;
    }

    private Order cancellableOrder() {
        Order lock = new Order();
        lock.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        Order snapshots = new Order();
        OrderItem first = new OrderItem();
        first.setSkuId(11L);
        first.setQuantity(2);
        OrderItem second = new OrderItem();
        second.setSkuId(12L);
        second.setQuantity(1);
        snapshots.setItems(List.of(first, second));
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(lock);
        when(orders.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(snapshots);
        return lock;
    }
}
