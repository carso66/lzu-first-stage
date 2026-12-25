package com.xingyun.training.pay.server;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.model.payment.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 通过隔离的 H2 库验证领域门面及其仓储委托。
 * <p>W3 本轮第 9 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:pay_step9_facades;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@Transactional
class PayDomainFacadeIntegrationTest {

    /** 装配后的订单领域门面。 */
    @Autowired
    private OrderDomainFacade orders;

    /** 装配后的支付领域门面。 */
    @Autowired
    private PaymentDomainFacade payments;

    @Test
    void returnsSameOrderErrorForMissingOrderAndOtherBuyer() {
        // Arrange
        Order order = saveCreatedOrder();

        // Act / Assert
        assertThat(orders.getByOrderNo(11L, order.getOrderNo()).getItems()).hasSize(1);
        assertThat(orders.page(11L, 1, 10, OrderStatus.CREATED).getList()).containsExactly(order);
        assertThat(orders.page(12L, 1, 10, null).getList()).isEmpty();
        assertThatThrownBy(() -> orders.getByOrderNo(12L, order.getOrderNo()))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.getCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND.getCode()));
        assertThatThrownBy(() -> orders.getByOrderNo(11L, "MISSING"))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.getCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND.getCode()));
    }

    @Test
    void keepsExpectedAbsenceForPaymentLookupByOrderAndReportsMissingPaymentNo() {
        // Arrange
        Order order = saveCreatedOrder();
        Payment payment = initialPayment(order.getOrderNo());

        // Act / Assert
        assertThat(payments.findByOrderNo(order.getOrderNo())).isEmpty();
        assertThatThrownBy(() -> payments.getByPaymentNo(payment.getPaymentNo()))
                .isInstanceOfSatisfying(BizException.class,
                        error -> assertThat(error.getCode()).isEqualTo(ErrorCode.PAYMENT_NOT_FOUND.getCode()));
        payments.save(payment);
        assertThat(payments.findByOrderNo(order.getOrderNo())).contains(payment);
        assertThat(payments.getByPaymentNo(payment.getPaymentNo()).getAmount()).isEqualTo(1000L);
    }

    @Test
    void passesEachConditionalUpdateResultThroughToTheCaller() {
        // Arrange
        Order order = saveCreatedOrder();
        Payment payment = payments.save(initialPayment(order.getOrderNo()));

        // Act / Assert
        assertThat(orders.markPaidIfCreated(order.getOrderNo())).isEqualTo(1);
        assertThat(orders.markPaidIfCreated(order.getOrderNo())).isZero();
        assertThat(orders.getByOrderNo(11L, order.getOrderNo()).getStatus()).isEqualTo(OrderStatus.PAID);

        assertThat(payments.markSuccessIfInit(payment.getPaymentNo())).isEqualTo(1);
        assertThat(payments.markSuccessIfInit(payment.getPaymentNo())).isZero();
        assertThat(payments.getByPaymentNo(payment.getPaymentNo()).getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }

    /** 在测试事务内保存一笔属于买家 11 的待支付订单。 */
    private Order saveCreatedOrder() {
        OrderItem item = new OrderItem();
        item.setSkuId(101L);
        item.setProductName("商品 A");
        item.setPrice(1000L);
        item.setQuantity(1);
        item.setAmount(1000L);

        Order order = new Order();
        order.setOrderNo("W3-DOMAIN-ORDER");
        order.setBuyerId(11L);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(1000L);
        order.setItems(List.of(item));
        return orders.save(order);
    }

    /** 准备一张尚未保存的初始化支付单。 */
    private static Payment initialPayment(String orderNo) {
        Payment payment = new Payment();
        payment.setOrderNo(orderNo);
        payment.setPaymentNo("W3-DOMAIN-PAY");
        payment.setStatus(PaymentStatus.INIT);
        payment.setAmount(1000L);
        return payment;
    }
}
