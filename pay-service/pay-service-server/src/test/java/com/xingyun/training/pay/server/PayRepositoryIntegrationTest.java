package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * 在独立 H2 内存库中验证交易仓储和 MyBatis-Plus 装配。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:pay_step7_repository;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
@Transactional
class PayRepositoryIntegrationTest {

    /** 实际 Spring 装配的订单仓储。 */
    @Autowired
    private OrderRepository orders;

    /** 实际 Spring 装配的支付仓储。 */
    @Autowired
    private PaymentRepository payments;

    /** 直接核对 H2 库表状态。 */
    @Autowired
    private JdbcTemplate jdbc;

    /** 由测试模拟调用方开启写事务。 */
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void savesOrderWithTwoSnapshotsAndReadsItOnlyForItsBuyer() {
        // Arrange
        Order order = newOrder("W3-DETAIL", 11L, OrderStatus.CREATED);

        // Act
        Order saved = orders.save(order);
        Order stored = orders.findByBuyerIdAndOrderNo(11L, order.getOrderNo()).orElseThrow();

        // Assert
        assertThat(stored).isEqualTo(saved);
        assertThat(saved.getId()).isPositive();
        assertThat(saved.getAmount()).isEqualTo(4500L);
        assertThat(saved.getCreatedAt()).isPositive().isEqualTo(saved.getUpdatedAt());
        assertThat(saved.getVersion()).isEqualTo(BaseEntity.INITIAL_VERSION);
        assertThat(stored.getItems()).extracting(OrderItem::getSkuId).containsExactly(101L, 102L);
        assertThat(stored.getItems()).extracting(OrderItem::getProductName).containsExactly("商品 A", "商品 B");
        assertThat(stored.getItems()).extracting(OrderItem::getPrice).containsExactly(1000L, 2500L);
        assertThat(stored.getItems()).extracting(OrderItem::getAmount).containsExactly(2000L, 2500L);
        assertThat(saved.getItems()).allSatisfy(item -> assertThat(item.getId()).isPositive());
        assertThat(orders.findByBuyerIdAndOrderNo(12L, order.getOrderNo())).isEmpty();
    }

    @Test
    void pagesOnlyCurrentBuyerAndUsesStableOrderForTimestampTies() {
        // Arrange
        Order first = orders.save(newOrder("W3-PAGE-FIRST", 21L, OrderStatus.CREATED));
        Order second = orders.save(newOrder("W3-PAGE-SECOND", 21L, OrderStatus.PAID));
        Order other = orders.save(newOrder("W3-PAGE-OTHER", 22L, OrderStatus.PAID));
        jdbc.update("UPDATE orders SET created_at = ? WHERE order_no IN (?, ?, ?)",
                100L, first.getOrderNo(), second.getOrderNo(), other.getOrderNo());

        // Act
        PageResult<Order> firstPage = orders.page(21L, 1, 1, null);
        PageResult<Order> secondPage = orders.page(21L, 2, 1, null);
        PageResult<Order> paid = orders.page(21L, 1, 10, OrderStatus.PAID);
        PageResult<Order> empty = orders.page(23L, 1, 10, null);

        // Assert
        assertThat(firstPage.getTotal()).isEqualTo(2L);
        assertThat(firstPage.getSize()).isEqualTo(1);
        assertThat(firstPage.getList()).extracting(Order::getOrderNo).containsExactly(second.getOrderNo());
        assertThat(firstPage.getList().getFirst().getItems()).hasSize(2);
        assertThat(secondPage.getPage()).isEqualTo(2);
        assertThat(secondPage.getList()).extracting(Order::getOrderNo).containsExactly(first.getOrderNo());
        assertThat(paid.getTotal()).isEqualTo(1L);
        assertThat(paid.getList()).extracting(Order::getOrderNo).containsExactly(second.getOrderNo());
        assertThat(empty.getTotal()).isZero();
        assertThat(empty.getList()).isEmpty();
    }

    @Test
    void savesPaymentAndRejectsDuplicateOrderAndPaymentNumbers() {
        // Arrange
        Order order = orders.save(newOrder("W3-UNIQUE", 31L, OrderStatus.CREATED));
        Order otherOrder = orders.save(newOrder("W3-UNIQUE-OTHER", 31L, OrderStatus.CREATED));
        Payment payment = newPayment("W3-PAY-UNIQUE", order.getOrderNo(), PaymentStatus.INIT);

        // Act
        payments.save(payment);
        Payment duplicateOrder = newPayment("W3-PAY-SECOND", order.getOrderNo(), PaymentStatus.INIT);
        Payment duplicatePaymentNo = newPayment(payment.getPaymentNo(), otherOrder.getOrderNo(), PaymentStatus.INIT);

        // Assert
        assertThat(payment.getId()).isPositive();
        assertThat(payments.findByOrderNo(order.getOrderNo())).contains(payment);
        assertThatThrownBy(() -> payments.save(duplicateOrder)).isInstanceOf(DuplicateKeyException.class);
        assertThatThrownBy(() -> payments.save(duplicatePaymentNo)).isInstanceOf(DuplicateKeyException.class);
        assertThat(payments.findByPaymentNo(payment.getPaymentNo())).contains(payment);
        assertThat(payments.findByOrderNo(otherOrder.getOrderNo())).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payment WHERE order_no = ?",
                Integer.class, order.getOrderNo())).isEqualTo(1);
    }

    @Test
    void marksOnlyCreatedOrderAsPaid() {
        // Arrange
        Order created = orders.save(newOrder("W3-ORDER-CREATED", 41L, OrderStatus.CREATED));
        Order cancelled = orders.save(newOrder("W3-ORDER-CANCELLED", 41L, OrderStatus.CANCELLED));

        // Act
        int changed = orders.markPaidIfCreated(created.getOrderNo());
        Order paid = orders.findByBuyerIdAndOrderNo(41L, created.getOrderNo()).orElseThrow();
        int repeated = orders.markPaidIfCreated(created.getOrderNo());
        int rejected = orders.markPaidIfCreated(cancelled.getOrderNo());

        // Assert
        assertThat(changed).isEqualTo(1);
        assertThat(repeated).isZero();
        assertThat(rejected).isZero();
        assertThat(paid.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(paid.getAmount()).isEqualTo(created.getAmount());
        assertThat(paid.getCreatedAt()).isEqualTo(created.getCreatedAt());
        assertThat(paid.getItems()).isEqualTo(created.getItems());
        assertThat(orders.findByBuyerIdAndOrderNo(41L, created.getOrderNo())).contains(paid);
        assertThat(orders.findByBuyerIdAndOrderNo(41L, cancelled.getOrderNo())).contains(cancelled);
    }

    @Test
    void marksOnlyInitPaymentAsSuccess() {
        // Arrange
        Order order = orders.save(newOrder("W3-PAY-INIT-ORDER", 51L, OrderStatus.CREATED));
        Order other = orders.save(newOrder("W3-PAY-FAILED-ORDER", 51L, OrderStatus.CREATED));
        Payment initial = payments.save(newPayment("W3-PAY-INIT", order.getOrderNo(), PaymentStatus.INIT));
        Payment failed = payments.save(newPayment("W3-PAY-FAILED", other.getOrderNo(), PaymentStatus.FAILED));

        // Act
        int changed = payments.markSuccessIfInit(initial.getPaymentNo());
        Payment success = payments.findByPaymentNo(initial.getPaymentNo()).orElseThrow();
        int repeated = payments.markSuccessIfInit(initial.getPaymentNo());
        int rejected = payments.markSuccessIfInit(failed.getPaymentNo());

        // Assert
        assertThat(changed).isEqualTo(1);
        assertThat(repeated).isZero();
        assertThat(rejected).isZero();
        assertThat(success.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(success.getAmount()).isEqualTo(initial.getAmount());
        assertThat(success.getCreatedAt()).isEqualTo(initial.getCreatedAt());
        assertThat(success.getOrderNo()).isEqualTo(initial.getOrderNo());
        assertThat(payments.findByPaymentNo(initial.getPaymentNo())).contains(success);
        assertThat(payments.findByPaymentNo(failed.getPaymentNo())).contains(failed);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollsBackMainRowAndFirstItemIfSecondItemCannotBeSaved() {
        // Arrange
        Order order = newOrder("W3-ORDER-ROLLBACK", 61L, OrderStatus.CREATED);
        order.getItems().get(1).setQuantity(null);
        var callerTransaction = new TransactionTemplate(transactionManager);

        // Act
        var failure = catchThrowable(() -> callerTransaction.executeWithoutResult(status -> orders.save(order)));

        // Assert
        assertThat(failure).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE order_no = ?",
                Integer.class, order.getOrderNo())).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM order_item WHERE order_no = ?",
                Integer.class, order.getOrderNo())).isZero();
        assertThat(order.getId()).isNull();
        assertThat(order.getItems()).allSatisfy(item -> assertThat(item.getId()).isNull());
    }

    /** 生成包含两条独立成交快照的订单。 */
    private static Order newOrder(String orderNo, Long buyerId, OrderStatus status) {
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        order.setAmount(4500L);
        order.setItems(List.of(
                newItem(101L, "商品 A", 1000L, 2),
                newItem(102L, "商品 B", 2500L, 1)));
        return order;
    }

    /** 生成一条成交快照。 */
    private static OrderItem newItem(Long skuId, String name, Long price, int quantity) {
        OrderItem item = new OrderItem();
        item.setSkuId(skuId);
        item.setProductName(name);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(price * quantity);
        return item;
    }

    /** 生成待写入的支付单。 */
    private static Payment newPayment(String paymentNo, String orderNo, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(4500L);
        payment.setStatus(status);
        return payment;
    }
}
