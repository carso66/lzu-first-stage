package com.xingyun.training.pay.server;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.domain.impl.OrderDomainFacadeImpl;
import com.xingyun.training.pay.application.facade.domain.impl.PaymentDomainFacadeImpl;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentChannelEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

/**
 * <p> @description 使用真实交易库验证回调原子性和支付唯一键冲突恢复。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:trade_commands;MODE=MySQL;DATABASE_TO_LOWER=TRUE")
class TradeCommandIntegrationTest {

    private static final long ACCOUNT_ID = 100L;

    @Autowired
    private PaymentCmdFacade paymentCmd;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private PaymentRepository payments;
    @Autowired
    private JdbcTemplate jdbc;

    @SpyBean
    private OrderDomainFacadeImpl orderFacade;
    @SpyBean
    private PaymentDomainFacadeImpl paymentFacade;

    @AfterEach
    void clearContext() {
        UserContextHolder.clear();
    }

    @Test
    void rollsBackPaymentIfOrderUpdateFailsThenAllowsCallbackToSucceed() {
        // Arrange
        Order order = insertOrder("ORD-CALLBACK");
        String paymentNo = "PAY-CALLBACK";
        Payment original = payments.save(PaymentDomainService.create(paymentNo, order));
        doThrow(new BizException(PayServiceErrorCode.INVALID_STATUS)).doCallRealMethod()
                .when(orderFacade).markPaid(any(Order.class));

        // Act
        BizException failure = assertThrows(BizException.class, () -> paymentCmd.mockSuccess(paymentNo));
        Payment afterRollback = payments.findByPaymentNo(paymentNo).orElseThrow();
        Order orderAfterRollback = orders.findByOrderNo("ORD-CALLBACK").orElseThrow();
        PaymentResponse success = paymentCmd.mockSuccess(paymentNo);
        Payment persisted = payments.findByPaymentNo(paymentNo).orElseThrow();
        PaymentResponse repeated = paymentCmd.mockSuccess(paymentNo);

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, failure.getErrorCode());
        assertEquals(PaymentStatusEnum.INIT, afterRollback.getPaymentInfo().getStatus());
        assertEquals(original.getUpdatedAt(), afterRollback.getUpdatedAt());
        assertEquals(OrderStatusEnum.CREATED, orderAfterRollback.getOrderInfo().getStatus());
        assertEquals("SUCCESS", success.getStatus());
        assertEquals(success, repeated);
        assertEquals(OrderStatusEnum.PAID, orders.findByOrderNo("ORD-CALLBACK").orElseThrow().getOrderInfo().getStatus());
        assertEquals(persisted, payments.findByPaymentNo(paymentNo).orElseThrow());
    }

    @Test
    void recoversFromActualOrderUniqueIndexViolation() {
        // Arrange
        String orderNo = "ORD-UNIQUE-CONFLICT";
        Order order = insertOrder(orderNo);
        Payment existing = payments.save(PaymentDomainService.create("PAY-EXISTING", order));
        doReturn(Optional.empty()).doCallRealMethod().when(paymentFacade).findByOrderNoForUpdate(orderNo);
        UserContextHolder.set(new UserContext(ACCOUNT_ID, 23L, "BUYER", "买家"));
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo(orderNo);
        request.setChannel(PaymentChannelEnum.MOCK_CODE);

        // Act
        PaymentResponse response = paymentCmd.create(request);

        // Assert
        assertEquals(existing.getPaymentInfo().getPaymentNo(), response.getPaymentNo());
        assertEquals("INIT", response.getStatus());
        assertEquals(4500L, response.getAmount());
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM payment WHERE order_no = ?", Long.class, orderNo));
    }

    private Order insertOrder(String orderNo) {
        Order order = new Order();
        order.getOrderInfo().setOrderNo(orderNo);
        order.getOrderInfo().setAccountId(ACCOUNT_ID);
        order.getOrderInfo().setBuyerId(23L);
        order.getOrderInfo().setAmount(4500L);
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        return orders.save(order);
    }
}
