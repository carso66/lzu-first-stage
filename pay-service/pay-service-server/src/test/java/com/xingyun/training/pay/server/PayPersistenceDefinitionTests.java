package com.xingyun.training.pay.server;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.domain.service.TokenService;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 第5步持久化定义验证：使用真实 Mapper、H2 表及索引，不模拟数据库。
 * 这些测试不替代第7步仓储及第10步应用事务的测试。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@SpringBootTest
@AutoConfigureMockMvc
@MockBean(TokenService.class)
@Transactional
class PayPersistenceDefinitionTests {

    @Autowired
    private OrderMapper orders;

    @Autowired
    private OrderItemMapper items;

    @Autowired
    private PaymentMapper payments;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void mapsOrderColumnsGeneratedIdAndDatabaseDefaults() {
        // Arrange
        OrderPO order = order("DEF-ORDER", 20L);
        order.setCreatedAt(1_798_000_000_123L);
        order.setUpdatedAt(1_798_000_000_456L);

        // Act
        assertEquals(1, orders.insert(order));
        OrderPO stored = orders.selectById(order.getId());

        // Assert
        assertNotNull(order.getId());
        assertTrue(order.getId() > 0);
        assertEquals("DEF-ORDER", stored.getOrderNo());
        assertEquals(20L, stored.getBuyerId());
        assertEquals(4500L, stored.getAmount());
        assertEquals("CREATED", stored.getStatus());
        assertEquals(0, stored.getVersion());
        assertEquals(order.getCreatedAt(), stored.getCreatedAt());
        assertEquals(order.getUpdatedAt(), stored.getUpdatedAt());
    }

    @Test
    void mapsItemSnapshotOwnershipAndDeductionId() {
        // Arrange
        OrderItemPO item = item("DEF-SNAPSHOT");
        item.setProductName("下单时名称");
        item.setDeductRequestId("DEF-SNAPSHOT-SKU101");
        item.setCreatedAt(1_798_000_000_123L);

        // Act
        assertEquals(1, items.insert(item));
        OrderItemPO stored = items.selectById(item.getId());

        // Assert
        assertNotNull(item.getId());
        assertEquals("DEF-SNAPSHOT", stored.getOrderNo());
        assertEquals(101L, stored.getSkuId());
        assertEquals("下单时名称", stored.getProductName());
        assertEquals(1000L, stored.getPrice());
        assertEquals(2, stored.getQuantity());
        assertEquals(2000L, stored.getAmount());
        assertEquals("DEF-SNAPSHOT-SKU101", stored.getDeductRequestId());
        assertEquals(item.getCreatedAt(), stored.getCreatedAt());
    }

    @Test
    void mapsPaymentColumnsAndInitialStatus() {
        // Arrange
        PaymentPO payment = payment("DEF-PAYMENT", "DEF-PAY-ORDER");
        payment.setCreatedAt(1_798_000_000_123L);
        payment.setUpdatedAt(1_798_000_000_456L);

        // Act
        assertEquals(1, payments.insert(payment));
        PaymentPO stored = payments.selectById(payment.getId());

        // Assert
        assertNotNull(payment.getId());
        assertEquals(payment.getPaymentNo(), stored.getPaymentNo());
        assertEquals(payment.getOrderNo(), stored.getOrderNo());
        assertEquals(4500L, stored.getAmount());
        assertEquals("INIT", stored.getStatus());
        assertEquals(payment.getIdempotentKey(), stored.getIdempotentKey());
        assertEquals(payment.getCreatedAt(), stored.getCreatedAt());
        assertEquals(payment.getUpdatedAt(), stored.getUpdatedAt());
        assertEquals(0, stored.getVersion());
    }

    @Test
    void uniqueOrderNumberRejectsDuplicate() {
        // Arrange
        orders.insert(order("DEF-DUP-ORDER", 20L));

        // Act & Assert
        assertThrows(DuplicateKeyException.class, () -> orders.insert(order("DEF-DUP-ORDER", 21L)));
    }

    @Test
    void uniquePaymentNumberRejectsDuplicateAcrossOrders() {
        // Arrange
        payments.insert(payment("DEF-DUP-PAY", "DEF-FIRST-ORDER"));

        // Act & Assert
        assertThrows(DuplicateKeyException.class,
                () -> payments.insert(payment("DEF-DUP-PAY", "DEF-SECOND-ORDER")));
    }

    @Test
    void uniquePaymentOrderRejectsSecondPayment() {
        // Arrange
        payments.insert(payment("DEF-FIRST-PAY", "DEF-ONLY-ORDER"));

        // Act & Assert
        assertThrows(DuplicateKeyException.class,
                () -> payments.insert(payment("DEF-SECOND-PAY", "DEF-ONLY-ORDER")));
    }

    @Test
    void conditionalUpdatesReportWhetherExpectedStateMatched() {
        // Arrange
        OrderPO order = order("DEF-CAS-ORDER", 20L);
        PaymentPO payment = payment("DEF-CAS-PAY", order.getOrderNo());
        orders.insert(order);
        payments.insert(payment);

        // Act
        int orderFirst = markOrderPaid(order.getOrderNo());
        int paymentFirst = markPaymentSuccess(payment.getPaymentNo());
        int orderRepeated = markOrderPaid(order.getOrderNo());
        int paymentRepeated = markPaymentSuccess(payment.getPaymentNo());

        // Assert
        assertEquals(1, orderFirst);
        assertEquals(1, paymentFirst);
        assertEquals(0, orderRepeated);
        assertEquals(0, paymentRepeated);
        assertEquals("PAID", orders.selectById(order.getId()).getStatus());
        assertEquals("SUCCESS", payments.selectById(payment.getId()).getStatus());
    }

    @Test
    void paginationPluginCountsAndLimitsWithinBuyerFilter() {
        // Arrange
        orders.insert(order("DEF-PAGE-1", 20L));
        orders.insert(order("DEF-PAGE-2", 20L));
        orders.insert(order("DEF-PAGE-3", 20L));
        orders.insert(order("DEF-OTHER-BUYER", 21L));

        // Act
        Page<OrderPO> page = orders.selectPage(new Page<>(2, 1), Wrappers.<OrderPO>lambdaQuery()
                .eq(OrderPO::getBuyerId, 20L)
                .orderByAsc(OrderPO::getId));

        // Assert
        assertEquals(3L, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals("DEF-PAGE-2", page.getRecords().getFirst().getOrderNo());
        assertEquals(20L, page.getRecords().getFirst().getBuyerId());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void oneLocalTransactionRollsBackOrderAndItemInserts() {
        // Arrange
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        String orderNo = "DEF-ROLLBACK-ORDER";

        // Act
        assertThrows(IllegalStateException.class, () -> transaction.execute(status -> {
            orders.insert(order(orderNo, 20L));
            items.insert(item(orderNo));
            throw new IllegalStateException("测试注入本地落库失败");
        }));

        // Assert
        assertEquals(0L, orders.selectCount(Wrappers.<OrderPO>lambdaQuery().eq(OrderPO::getOrderNo, orderNo)));
        assertEquals(0L, items.selectCount(Wrappers.<OrderItemPO>lambdaQuery().eq(OrderItemPO::getOrderNo, orderNo)));
    }

    private int markOrderPaid(String orderNo) {
        return orders.update(null, Wrappers.<OrderPO>lambdaUpdate()
                .eq(OrderPO::getOrderNo, orderNo)
                .eq(OrderPO::getStatus, "CREATED")
                .set(OrderPO::getStatus, "PAID"));
    }

    private int markPaymentSuccess(String paymentNo) {
        return payments.update(null, Wrappers.<PaymentPO>lambdaUpdate()
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .eq(PaymentPO::getStatus, "INIT")
                .set(PaymentPO::getStatus, "SUCCESS"));
    }

    private OrderPO order(String number, Long buyerId) {
        OrderPO order = new OrderPO();
        order.setOrderNo(number);
        order.setBuyerId(buyerId);
        order.setAmount(4500L);
        return order;
    }

    private OrderItemPO item(String orderNo) {
        OrderItemPO item = new OrderItemPO();
        item.setOrderNo(orderNo);
        item.setSkuId(101L);
        item.setProductName("测试快照");
        item.setPrice(1000L);
        item.setQuantity(2);
        item.setAmount(2000L);
        return item;
    }

    private PaymentPO payment(String number, String orderNo) {
        PaymentPO payment = new PaymentPO();
        payment.setPaymentNo(number);
        payment.setOrderNo(orderNo);
        payment.setAmount(4500L);
        payment.setIdempotentKey("TRACE-" + number);
        return payment;
    }
}
