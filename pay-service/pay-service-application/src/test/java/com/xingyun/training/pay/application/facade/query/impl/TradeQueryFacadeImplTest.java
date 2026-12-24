package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证订单快照、分页和支付归属查询。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class TradeQueryFacadeImplTest {

    private static final long ACCOUNT_ID = 100L;
    private static final String ORDER_NO = "ORD-TEST";
    private static final String PAYMENT_NO = "PAY-TEST";

    @Mock
    private OrderDomainFacade orders;
    @Mock
    private PaymentDomainFacade payments;
    private OrderQueryFacadeImpl orderQuery;
    private PaymentQueryFacadeImpl paymentQuery;

    @BeforeEach
    void setUp() {
        UserContextHolder.set(new UserContext(ACCOUNT_ID, 23L, "BUYER", "买家"));
        orderQuery = new OrderQueryFacadeImpl(orders);
        paymentQuery = new PaymentQueryFacadeImpl(payments, orders);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void mapsOrderFromLocalSnapshotAndPreservesEmptyPageMetadata() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setOrderNo(ORDER_NO);
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);
        OrderItem item = new OrderItem();
        item.setProductName("成交快照");
        item.setPrice(1000L);
        order.setItems(List.of(item));
        when(orders.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order);
        when(orders.page(ACCOUNT_ID, 4, 10, OrderStatusEnum.PAID)).thenReturn(PageResult.of(List.of(), 11, 4, 10));

        // Act
        OrderResponse detail = orderQuery.detail(ORDER_NO);
        PageResult<OrderResponse> page = orderQuery.page(4, 10, "PAID");

        // Assert
        assertEquals("PAID", detail.getStatus());
        assertEquals("成交快照", detail.getItems().getFirst().getProductName());
        assertEquals(1000L, detail.getItems().getFirst().getPrice());
        assertEquals(PageResult.of(List.of(), 11, 4, 10), page);
        verify(orders).page(ACCOUNT_ID, 4, 10, OrderStatusEnum.PAID);
    }

    @Test
    void rejectsInvalidStateFilterWithoutQueryingOrders() {
        // Arrange
        String invalidStatus = "UNKNOWN";

        // Act
        BizException error = assertThrows(BizException.class, () -> orderQuery.page(1, 10, invalidStatus));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, error.getErrorCode());
        verifyNoInteractions(orders);
    }

    @Test
    void readsOwnedPaymentUsingOrderAssociation() {
        // Arrange
        when(payments.getByPaymentNo(PAYMENT_NO)).thenReturn(payment());
        when(orders.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(new Order());

        // Act
        PaymentResponse response = paymentQuery.detail(PAYMENT_NO);

        // Assert
        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(4500L, response.getAmount());
        assertEquals("INIT", response.getStatus());
        verify(orders).getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
    }

    @Test
    void hidesPaymentOfAnotherAccount() {
        // Arrange
        when(payments.getByPaymentNo(PAYMENT_NO)).thenReturn(payment());
        when(orders.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID))
                .thenThrow(new BizException(PayServiceErrorCode.ORDER_NOT_FOUND));

        // Act
        BizException error = assertThrows(BizException.class, () -> paymentQuery.detail(PAYMENT_NO));

        // Assert
        assertEquals(PayServiceErrorCode.PAYMENT_NOT_FOUND, error.getErrorCode());
    }

    @Test
    void rejectsUnauthenticatedAndNonBuyerQueries() {
        // Arrange
        UserContextHolder.clear();

        // Act
        BizException missing = assertThrows(BizException.class, () -> orderQuery.detail(ORDER_NO));
        UserContextHolder.set(new UserContext(ACCOUNT_ID, 23L, "SELLER", "卖家"));
        BizException seller = assertThrows(BizException.class, () -> paymentQuery.detail(PAYMENT_NO));

        // Assert
        assertEquals(PayServiceErrorCode.UNAUTHORIZED, missing.getErrorCode());
        assertEquals(PayServiceErrorCode.FORBIDDEN, seller.getErrorCode());
        verifyNoInteractions(orders, payments);
    }

    private Payment payment() {
        Payment payment = new Payment();
        payment.getPaymentInfo().setOrderNo(ORDER_NO);
        payment.getPaymentInfo().setPaymentNo(PAYMENT_NO);
        payment.getPaymentInfo().setAmount(4500L);
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.INIT);
        return payment;
    }
}
