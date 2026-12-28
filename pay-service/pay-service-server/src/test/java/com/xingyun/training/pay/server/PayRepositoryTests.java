package com.xingyun.training.pay.server;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.TokenService;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 通过真实Spring仓储代理和H2验证第7步，不调用尚未实现的Cmd或DomainService。
 * @author 郭子杰
 * @date 2026-12-25
 */
@SpringBootTest
@AutoConfigureMockMvc
@MockBean(TokenService.class)
@Transactional
class PayRepositoryTests {

    @Autowired
    private OrderRepository orders;
    @Autowired
    private PaymentRepository payments;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderItemMapper itemMapper;
    @Autowired
    private PaymentMapper paymentMapper;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void savesCompleteOrderAndBackfillsAllEntityIdsAndMetadata() {
        // Arrange
        Order order = order("REPO-SNAPSHOT", 20L, OrderStatusEnum.CREATED);

        // Act
        assertThat(orders.save(order)).isSameAs(order);
        Order restored = orders.findByOrderNo(order.getOrderNo()).orElseThrow();

        // Assert
        assertNotNull(order.getId());
        assertNotNull(order.getCreatedAt());
        assertEquals(0, order.getVersion());
        for (OrderItem item : order.getItems()) {
            assertNotNull(item.getId());
            assertNotNull(item.getCreatedAt());
            assertEquals(0, item.getVersion());
        }
        assertThat(restored).usingRecursiveComparison().isEqualTo(order);
        order.getItems().getFirst().setProductName("内存改名");
        order.getItems().getFirst().setPrice(9999L);
        Order unchanged = orders.findByOrderNo(order.getOrderNo()).orElseThrow();
        assertEquals("REPO-SNAPSHOT名称101", unchanged.getItems().getFirst().getProductName());
        assertEquals(1000L, unchanged.getItems().getFirst().getPrice());
    }

    @Test
    void missingResourcesReturnEmptyOptionalsAndEmptyPage() {
        assertTrue(orders.findByOrderNo("MISSING").isEmpty());
        assertTrue(orders.findByOrderNoForUpdate("MISSING").isEmpty());
        assertTrue(payments.findByPaymentNo("MISSING").isEmpty());
        assertTrue(payments.findByOrderNo("MISSING").isEmpty());
        assertTrue(payments.findByPaymentNoForUpdate("MISSING").isEmpty());
        assertTrue(payments.findByOrderNoForUpdate("MISSING").isEmpty());
        assertTrue(orders.page(99L, 1, 10, null).getList().isEmpty());
    }

    @Test
    void filtersPagesByTrustedBuyerAndStateAndLoadsMatchingSnapshots() {
        // Arrange
        orders.save(order("REPO-PAGE-1", 20L, OrderStatusEnum.CREATED));
        orders.save(order("REPO-PAGE-2", 20L, OrderStatusEnum.PAID));
        orders.save(order("REPO-PAGE-3", 20L, OrderStatusEnum.CREATED));
        orders.save(order("REPO-OTHER", 21L, OrderStatusEnum.CREATED));

        // Act
        PageResult<Order> first = orders.page(20L, 1, 1, OrderStatusEnum.CREATED);
        PageResult<Order> second = orders.page(20L, 2, 1, OrderStatusEnum.CREATED);
        PageResult<Order> beyond = orders.page(20L, 9, 1, OrderStatusEnum.CREATED);

        // Assert
        assertEquals(2L, first.getTotal());
        assertEquals("REPO-PAGE-3", first.getList().getFirst().getOrderNo());
        assertEquals("REPO-PAGE-1", second.getList().getFirst().getOrderNo());
        assertEquals(2, first.getList().getFirst().getItems().size());
        assertEquals("REPO-PAGE-3名称101", first.getList().getFirst().getItems().getFirst().getProductName());
        assertEquals(2L, beyond.getTotal());
        assertTrue(beyond.getList().isEmpty());
    }

    @Test
    void savesPaymentAndReadsCurrentRowsAfterOrderLock() {
        // Arrange
        Order order = orders.save(order("REPO-LOCK", 20L, OrderStatusEnum.CREATED));
        Payment payment = payments.save(payment("REPO-LOCK-PAY", order.getOrderNo()));

        // Act：统一先读订单锁，再获得支付锁。
        Order locked = orders.findByOrderNoForUpdate(order.getOrderNo()).orElseThrow();
        Payment byOrder = payments.findByOrderNoForUpdate(locked.getOrderNo()).orElseThrow();
        Payment byNumber = payments.findByPaymentNoForUpdate(payment.getPaymentNo()).orElseThrow();

        // Assert
        assertNotNull(payment.getId());
        assertNotNull(payment.getCreatedAt());
        assertEquals(0, payment.getVersion());
        assertThat(byOrder).usingRecursiveComparison().isEqualTo(payment);
        assertThat(byNumber).usingRecursiveComparison().isEqualTo(payment);
        assertThat(payments.findByOrderNo(order.getOrderNo()).orElseThrow())
                .usingRecursiveComparison().isEqualTo(payment);
        assertThat(payments.findByPaymentNo(payment.getPaymentNo()).orElseThrow())
                .usingRecursiveComparison().isEqualTo(payment);
        assertThat(locked).usingRecursiveComparison().isEqualTo(order);
    }

    @Test
    void conditionalUpdatesDoNotOverwriteOtherConcurrentFields() {
        // Arrange
        Order order = orders.save(order("REPO-CAS", 20L, OrderStatusEnum.CREATED));
        Payment payment = payments.save(payment("REPO-CAS-PAY", order.getOrderNo()));
        orderMapper.update(null, Wrappers.<OrderPO>lambdaUpdate().eq(OrderPO::getId, order.getId()).set(OrderPO::getAmount, 9000L));
        paymentMapper.update(null, Wrappers.<PaymentPO>lambdaUpdate().eq(PaymentPO::getId, payment.getId()).set(PaymentPO::getAmount, 9000L));

        // Act
        assertTrue(orders.updateStatus(order.getOrderNo(), OrderStatusEnum.CREATED, OrderStatusEnum.PAID));
        assertTrue(payments.updateStatus(payment.getPaymentNo(), PaymentStatusEnum.INIT, PaymentStatusEnum.SUCCESS));
        assertFalse(orders.updateStatus(order.getOrderNo(), OrderStatusEnum.CREATED, OrderStatusEnum.PAID));
        assertFalse(payments.updateStatus(payment.getPaymentNo(), PaymentStatusEnum.INIT, PaymentStatusEnum.SUCCESS));

        // Assert：旧领域对象的4500没有覆盖后来写入的9000。
        assertEquals(9000L, orders.findByOrderNo(order.getOrderNo()).orElseThrow().getAmount());
        assertEquals(9000L, payments.findByPaymentNo(payment.getPaymentNo()).orElseThrow().getAmount());
        assertEquals(OrderStatusEnum.PAID, orders.findByOrderNo(order.getOrderNo()).orElseThrow().getStatus());
        assertEquals(PaymentStatusEnum.SUCCESS, payments.findByPaymentNo(payment.getPaymentNo()).orElseThrow().getStatus());
    }

    @Test
    void duplicateOrderIsRejectedWithoutTreatingSaveAsUpdate() {
        orders.save(order("REPO-DUP", 20L, OrderStatusEnum.CREATED));
        assertThrows(DuplicateKeyException.class, () -> orders.save(order("REPO-DUP", 21L, OrderStatusEnum.CREATED)));
    }

    @Test
    void sameOrderCannotAcquireSecondPaymentRow() {
        payments.save(payment("REPO-PAY-1", "REPO-ONE-ORDER"));
        assertThrows(DuplicateKeyException.class, () -> payments.save(payment("REPO-PAY-2", "REPO-ONE-ORDER")));
    }

    @Test
    void samePaymentNumberCannotBeReusedForAnotherOrder() {
        payments.save(payment("REPO-ONE-PAY", "REPO-ORDER-1"));
        assertThrows(DuplicateKeyException.class, () -> payments.save(payment("REPO-ONE-PAY", "REPO-ORDER-2")));
    }

    @Test
    void rejectsObjectsWithExistingIdsBeforeTheyCanOverwriteRows() {
        Order order = order("REPO-EXISTING", 20L, OrderStatusEnum.CREATED);
        order.setId(100L);
        Payment payment = payment("REPO-EXISTING-PAY", order.getOrderNo());
        payment.setId(100L);
        assertEquals(400, assertThrows(BizException.class, () -> orders.save(order)).getCode());
        assertEquals(400, assertThrows(BizException.class, () -> payments.save(payment)).getCode());
    }

    @Test
    void legacyNullDeductionIdIsReadWithoutGeneratingNewIdentity() {
        Order order = order("REPO-LEGACY", 20L, OrderStatusEnum.CREATED);
        order.getItems().getFirst().setDeductRequestId(null);
        orders.save(order);
        assertNull(orders.findByOrderNo(order.getOrderNo()).orElseThrow().getItems().getFirst().getDeductRequestId());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void writesAndLocksRequireCallerTransaction() {
        assertThrows(IllegalTransactionStateException.class,
                () -> orders.save(order("NO-TX", 20L, OrderStatusEnum.CREATED)));
        assertThrows(IllegalTransactionStateException.class, () -> payments.save(payment("NO-TX-PAY", "NO-TX")));
        assertThrows(IllegalTransactionStateException.class, () -> orders.findByOrderNoForUpdate("NO-TX"));
        assertThrows(IllegalTransactionStateException.class, () -> payments.findByOrderNoForUpdate("NO-TX"));
        assertThrows(IllegalTransactionStateException.class, () -> payments.findByPaymentNoForUpdate("NO-TX-PAY"));
        assertThrows(IllegalTransactionStateException.class,
                () -> orders.updateStatus("NO-TX", OrderStatusEnum.CREATED, OrderStatusEnum.PAID));
        assertThrows(IllegalTransactionStateException.class,
                () -> payments.updateStatus("NO-TX-PAY", PaymentStatusEnum.INIT, PaymentStatusEnum.SUCCESS));
        assertTrue(orders.findByOrderNo("NO-TX").isEmpty());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void secondItemDatabaseFailureRollsBackHeaderAndFirstItemThroughRealRepository() {
        // Arrange
        Order order = order("REPO-FAIL-ITEM", 20L, OrderStatusEnum.CREATED);
        order.getItems().get(1).setPrice(null);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        // Act：第二条明细触发数据库NOT NULL约束，第一条已执行insert。
        assertThrows(DataIntegrityViolationException.class, () -> transaction.execute(status -> orders.save(order)));

        // Assert：事务结束后重新查询，无主单、无部分明细。
        assertTrue(orders.findByOrderNo(order.getOrderNo()).isEmpty());
        assertEquals(0L, itemMapper.selectCount(Wrappers.<OrderItemPO>lambdaQuery().eq(OrderItemPO::getOrderNo, order.getOrderNo())));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void oneCallerTransactionRollsBackBothAggregates() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        assertThrows(IllegalStateException.class, () -> transaction.execute(status -> {
            orders.save(order("REPO-TWO-ROOTS", 20L, OrderStatusEnum.CREATED));
            payments.save(payment("REPO-TWO-PAY", "REPO-TWO-ROOTS"));
            throw new IllegalStateException("测试注入跨聚合本地失败");
        }));
        assertTrue(orders.findByOrderNo("REPO-TWO-ROOTS").isEmpty());
        assertTrue(payments.findByPaymentNo("REPO-TWO-PAY").isEmpty());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void eightConcurrentExpectedStateUpdatesHaveOneWinner() throws Exception {
        String number = "CAS-" + UUID.randomUUID();
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> orders.save(order(number, 20L, OrderStatusEnum.CREATED)));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < 8; i++) {
                results.add(pool.submit(() -> {
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("测试启动屏障超时");
                    }
                    return new TransactionTemplate(transactionManager).execute(status ->
                            orders.updateStatus(number, OrderStatusEnum.CREATED, OrderStatusEnum.PAID));
                }));
            }
            start.countDown();
            int winners = 0;
            for (Future<Boolean> result : results) {
                if (Boolean.TRUE.equals(result.get(15, TimeUnit.SECONDS))) {
                    winners++;
                }
            }
            assertEquals(1, winners);
            assertEquals(OrderStatusEnum.PAID, orders.findByOrderNo(number).orElseThrow().getStatus());
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
            transaction.executeWithoutResult(status -> {
                itemMapper.delete(Wrappers.<OrderItemPO>lambdaQuery().eq(OrderItemPO::getOrderNo, number));
                orderMapper.delete(Wrappers.<OrderPO>lambdaQuery().eq(OrderPO::getOrderNo, number));
            });
        }
    }

    private Order order(String number, Long buyerId, OrderStatusEnum status) {
        Order order = new Order();
        order.setOrderNo(number);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        order.setAmount(4500L);
        order.setItems(List.of(item(number, 101L, 1000L, 2), item(number, 102L, 2500L, 1)));
        return order;
    }

    private OrderItem item(String number, Long skuId, Long price, int quantity) {
        OrderItem item = new OrderItem();
        item.setSkuId(skuId);
        item.setProductName(number + "名称" + skuId);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(price * quantity);
        item.setDeductRequestId(number + "-SKU" + skuId);
        return item;
    }

    private Payment payment(String paymentNo, String orderNo) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(4500L);
        payment.setStatus(PaymentStatusEnum.INIT);
        payment.setIdempotentKey("TRACE-" + paymentNo);
        return payment;
    }
}
