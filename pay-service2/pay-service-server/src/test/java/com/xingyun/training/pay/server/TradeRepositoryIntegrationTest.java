package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 使用 H2 验证交易仓储查询、条件更新、唯一约束和事务回滚。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TradeRepositoryIntegrationTest {

    private static final long ACCOUNT_ID = 100L;
    private static final long OTHER_ACCOUNT_ID = 101L;
    private static final long BUYER_ID = 23L;
    private static final long AMOUNT = 4500L;

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Transactional
    void shouldSaveSnapshotAndLockOnlyTheOrderHeader() {
        // Arrange
        Order order = newOrder("ORD-SNAPSHOT", ACCOUNT_ID);
        OrderItem firstItem = newItem(105L, "成交商品甲", 1000L, 2);
        OrderItem secondItem = newItem(101L, "成交商品乙", 2500L, 1);
        order.setItems(List.of(firstItem, secondItem));

        // Act
        orderRepository.save(order);
        Order detail = orderRepository.findByOrderNoAndAccountId("ORD-SNAPSHOT", ACCOUNT_ID).orElseThrow();
        Order locked = orderRepository.findByOrderNoAndAccountIdForUpdate("ORD-SNAPSHOT", ACCOUNT_ID).orElseThrow();
        Order callbackLock = orderRepository.findByOrderNoForUpdate("ORD-SNAPSHOT").orElseThrow();

        // Assert
        assertNotNull(order.getId());
        assertNotNull(firstItem.getId());
        assertNotNull(secondItem.getId());
        assertTrue(secondItem.getId() > firstItem.getId());
        assertNotNull(order.getCreatedAt());
        assertEquals(order.getCreatedAt(), firstItem.getCreatedAt());
        assertEquals(order.getCreatedAt(), order.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, order.getVersion());
        assertEquals(OrderStatusEnum.CREATED, order.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.NONE, order.getOrderInfo().getStockRestoreStatus());
        assertEquals(order, detail);
        assertEquals(order, orderRepository.findByOrderNo("ORD-SNAPSHOT").orElseThrow());
        assertEquals(List.of("成交商品甲", "成交商品乙"),
                detail.getItems().stream().map(OrderItem::getProductName).toList());
        assertEquals(order.getOrderInfo(), locked.getOrderInfo());
        assertTrue(locked.getItems().isEmpty());
        assertEquals(locked, callbackLock);
        assertTrue(orderRepository.findByOrderNoAndAccountId("ORD-SNAPSHOT", OTHER_ACCOUNT_ID).isEmpty());
        assertTrue(orderRepository.findByOrderNoAndAccountIdForUpdate("ORD-SNAPSHOT", OTHER_ACCOUNT_ID).isEmpty());
        assertTrue(orderRepository.findByOrderNoForUpdate("ORD-MISSING").isEmpty());
    }

    @Test
    @Transactional
    void shouldPageOwnedOrdersAndAttachOnlyTheirItems() {
        // Arrange
        Order older = orderRepository.save(newOrder("ORD-OLDER", ACCOUNT_ID));
        Order first = newOrder("ORD-TIE-FIRST", ACCOUNT_ID);
        first.setItems(List.of(newItem(1L, "第一单快照", 4500L, 1)));
        orderRepository.save(first);
        Order second = newOrder("ORD-TIE-SECOND", ACCOUNT_ID);
        second.setItems(List.of(newItem(8L, "第二单快照甲", 1000L, 2),
                newItem(2L, "第二单快照乙", 2500L, 1)));
        orderRepository.save(second);
        Order foreign = orderRepository.save(newOrder("ORD-FOREIGN", OTHER_ACCOUNT_ID));
        jdbcTemplate.update("UPDATE orders SET created_at = ?", 2000L);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE id = ?", 1000L, older.getId());
        orderRepository.markPaid(first.getOrderInfo().getOrderNo(), 3000L);
        orderRepository.markPaid(foreign.getOrderInfo().getOrderNo(), 3000L);

        // Act
        PageResult<Order> page = orderRepository.page(ACCOUNT_ID, 1, 2, null);
        PageResult<Order> next = orderRepository.page(ACCOUNT_ID, 2, 2, null);
        PageResult<Order> paid = orderRepository.page(ACCOUNT_ID, 1, 2, OrderStatusEnum.PAID);
        PageResult<Order> empty = orderRepository.page(ACCOUNT_ID, 3, 2, null);

        // Assert
        assertEquals(3L, page.getTotal());
        assertEquals(List.of(second.getId(), first.getId()), page.getList().stream().map(Order::getId).toList());
        assertEquals(second.getItems(), page.getList().get(0).getItems());
        assertEquals(first.getItems(), page.getList().get(1).getItems());
        assertEquals(older.getId(), next.getList().getFirst().getId());
        assertTrue(next.getList().getFirst().getItems().isEmpty());
        assertEquals(1L, paid.getTotal());
        assertEquals(first.getId(), paid.getList().getFirst().getId());
        assertEquals(PageResult.of(List.of(), 3L, 3, 2), empty);
    }

    @Test
    @Transactional
    void shouldOnlyApplyOrderTransitionsFromTheirExpectedStates() {
        // Arrange
        String paidNo = "ORD-PAID";
        String cancelledNo = "ORD-CANCEL";
        Order forPayment = orderRepository.save(newOrder(paidNo, ACCOUNT_ID));
        Order forCancellation = newOrder(cancelledNo, ACCOUNT_ID);
        forCancellation.setItems(List.of(newItem(105L, "取消订单快照", 1500L, 3)));
        orderRepository.save(forCancellation);
        long now = forPayment.getUpdatedAt() + 1000L;

        // Act
        int paid = orderRepository.markPaid(paidNo, now);
        int repeatedPay = orderRepository.markPaid(paidNo, now + 1);
        int cancelPaid = orderRepository.cancel(paidNo, ACCOUNT_ID, now + 1);
        int foreignCancel = orderRepository.cancel(cancelledNo, OTHER_ACCOUNT_ID, now);
        int restoreCreated = orderRepository.markStockRestored(cancelledNo, ACCOUNT_ID, now);
        int cancelled = orderRepository.cancel(cancelledNo, ACCOUNT_ID, now);
        Order pending = orderRepository.findByOrderNo(cancelledNo).orElseThrow();
        int payCancelled = orderRepository.markPaid(cancelledNo, now + 1);
        int repeatedCancel = orderRepository.cancel(cancelledNo, ACCOUNT_ID, now + 1);
        long restoredAt = now + 2;
        int foreignRestore = orderRepository.markStockRestored(cancelledNo, OTHER_ACCOUNT_ID, restoredAt);
        int restored = orderRepository.markStockRestored(cancelledNo, ACCOUNT_ID, restoredAt);
        int repeatedRestore = orderRepository.markStockRestored(cancelledNo, ACCOUNT_ID, restoredAt + 1);
        Order currentPaid = orderRepository.findByOrderNo(paidNo).orElseThrow();
        Order currentCancelled = orderRepository.findByOrderNo(cancelledNo).orElseThrow();

        // Assert
        assertEquals(List.of(1, 0, 0, 0, 0, 1, 0, 0, 0, 1, 0),
                List.of(paid, repeatedPay, cancelPaid, foreignCancel, restoreCreated, cancelled, payCancelled,
                        repeatedCancel, foreignRestore, restored, repeatedRestore));
        assertEquals(OrderStatusEnum.PAID, currentPaid.getOrderInfo().getStatus());
        assertEquals(now, currentPaid.getUpdatedAt());
        assertEquals(StockRestoreStatusEnum.NONE, currentPaid.getOrderInfo().getStockRestoreStatus());
        assertEquals(OrderStatusEnum.CANCELLED, pending.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.PENDING, pending.getOrderInfo().getStockRestoreStatus());
        assertEquals(OrderStatusEnum.CANCELLED, currentCancelled.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.SUCCESS, currentCancelled.getOrderInfo().getStockRestoreStatus());
        assertEquals(restoredAt, currentCancelled.getUpdatedAt());
        assertEquals(AMOUNT, currentCancelled.getOrderInfo().getAmount());
        assertEquals(forCancellation.getCreatedAt(), currentCancelled.getCreatedAt());
        assertEquals(forCancellation.getItems(), currentCancelled.getItems());
    }

    @Test
    @Transactional
    void shouldQueryAndConditionallyUpdatePaymentsUnderTheOrderLock() {
        // Arrange
        String successOrderNo = "ORD-PAY-SUCCESS";
        String failedOrderNo = "ORD-PAY-FAILED";
        String successNo = "PAY-SUCCESS";
        String failedNo = "PAY-FAILED";
        orderRepository.save(newOrder(successOrderNo, ACCOUNT_ID));
        orderRepository.save(newOrder(failedOrderNo, ACCOUNT_ID));
        Payment initial = paymentRepository.save(newPayment(successNo, successOrderNo));
        paymentRepository.save(newPayment(failedNo, failedOrderNo));
        long now = initial.getUpdatedAt() + 1000L;

        // Act
        orderRepository.findByOrderNoForUpdate(successOrderNo).orElseThrow();
        Payment locked = paymentRepository.findByOrderNoForUpdate(successOrderNo).orElseThrow();
        Payment lockedByBoth = paymentRepository.findByPaymentNoAndOrderNoForUpdate(successNo, successOrderNo)
                .orElseThrow();
        int wrongOrder = paymentRepository.markSuccess(successNo, failedOrderNo, now);
        int success = paymentRepository.markSuccess(successNo, successOrderNo, now);
        int repeated = paymentRepository.markSuccess(successNo, successOrderNo, now + 1);
        int invalidFailure = paymentRepository.markFailed(successNo, successOrderNo, now + 1);
        orderRepository.findByOrderNoForUpdate(failedOrderNo).orElseThrow();
        paymentRepository.findByOrderNoForUpdate(failedOrderNo).orElseThrow();
        int failed = paymentRepository.markFailed(failedNo, failedOrderNo, now);
        int invalidSuccess = paymentRepository.markSuccess(failedNo, failedOrderNo, now + 1);
        Payment currentSuccess = paymentRepository.findByPaymentNo(successNo).orElseThrow();
        Payment currentFailed = paymentRepository.findByOrderNo(failedOrderNo).orElseThrow();

        // Assert
        assertEquals(List.of(0, 1, 0, 0, 1, 0),
                List.of(wrongOrder, success, repeated, invalidFailure, failed, invalidSuccess));
        assertNotNull(initial.getId());
        assertEquals(PaymentStatusEnum.INIT, initial.getPaymentInfo().getStatus());
        assertEquals(initial, locked);
        assertEquals(initial, lockedByBoth);
        assertEquals(PaymentStatusEnum.SUCCESS, currentSuccess.getPaymentInfo().getStatus());
        assertEquals(PaymentStatusEnum.FAILED, currentFailed.getPaymentInfo().getStatus());
        assertEquals(now, currentSuccess.getUpdatedAt());
        assertEquals(now, currentFailed.getUpdatedAt());
        assertEquals(AMOUNT, currentSuccess.getPaymentInfo().getAmount());
        assertEquals(initial.getCreatedAt(), currentSuccess.getCreatedAt());
        assertTrue(paymentRepository.findByPaymentNo("PAY-MISSING").isEmpty());
        assertTrue(paymentRepository.findByOrderNoForUpdate("ORD-MISSING").isEmpty());
        assertTrue(paymentRepository.findByPaymentNoAndOrderNoForUpdate(failedNo, successOrderNo).isEmpty());
    }

    @Test
    @Transactional
    void shouldRejectASecondPaymentForTheSameOrder() {
        // Arrange
        String orderNo = "ORD-PAY-UNIQUE";
        Payment first = paymentRepository.save(newPayment("PAY-FIRST", orderNo));
        Payment duplicate = newPayment("PAY-SECOND", orderNo);

        // Act
        assertThrows(DuplicateKeyException.class, () -> paymentRepository.save(duplicate));

        // Assert
        assertNull(duplicate.getId());
        assertEquals(first, paymentRepository.findByOrderNo(orderNo).orElseThrow());
        assertTrue(paymentRepository.findByPaymentNo("PAY-SECOND").isEmpty());
    }

    @Test
    void shouldRollBackHeaderAndEarlierItemsWhenAnItemInsertFails() {
        // Arrange
        String orderNo = "ORD-ROLLBACK";
        Order order = newOrder(orderNo, ACCOUNT_ID);
        OrderItem valid = newItem(1L, "可写入快照", 1000L, 2);
        OrderItem invalid = newItem(null, "缺少规格编号", 2500L, 1);
        order.setItems(List.of(valid, invalid));

        // Act
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionTemplate.executeWithoutResult(status -> orderRepository.save(order)));

        // Assert
        assertTrue(orderRepository.findByOrderNo(orderNo).isEmpty());
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_item WHERE order_no = ?", Long.class, orderNo));
        assertNull(order.getId());
        assertNull(valid.getId());
        assertNull(invalid.getId());
    }

    private Order newOrder(String orderNo, long accountId) {
        Order order = new Order();
        order.getOrderInfo().setOrderNo(orderNo);
        order.getOrderInfo().setAccountId(accountId);
        order.getOrderInfo().setBuyerId(BUYER_ID);
        order.getOrderInfo().setAmount(AMOUNT);
        return order;
    }

    private OrderItem newItem(Long skuId, String name, long price, int quantity) {
        OrderItem item = new OrderItem();
        item.setSkuId(skuId);
        item.setProductName(name);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(price * quantity);
        return item;
    }

    private Payment newPayment(String paymentNo, String orderNo) {
        Payment payment = new Payment();
        payment.getPaymentInfo().setPaymentNo(paymentNo);
        payment.getPaymentInfo().setOrderNo(orderNo);
        payment.getPaymentInfo().setAmount(AMOUNT);
        return payment;
    }
}
