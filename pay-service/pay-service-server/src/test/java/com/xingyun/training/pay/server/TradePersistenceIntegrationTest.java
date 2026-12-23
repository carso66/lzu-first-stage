package com.xingyun.training.pay.server;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description H2 验证交易表字段映射、自增主键、默认值与唯一约束。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class TradePersistenceIntegrationTest {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderItemMapper orderItemMapper;
    @Autowired
    private PaymentMapper paymentMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPersistOrderAndItemSnapshots() {
        // Arrange
        OrderPO order = new OrderPO();
        order.setOrderNo("ORD-MAPPING");
        order.setAccountId(100L);
        order.setBuyerId(23L);
        order.setStatus("CREATED");
        order.setAmount(4500L);
        order.setStockRestoreStatus("PENDING");
        order.setCreatedAt(1798000000000L);
        order.setUpdatedAt(1798000001000L);
        order.setVersion(0);
        OrderItemPO item = new OrderItemPO();
        item.setOrderNo(order.getOrderNo());
        item.setSkuId(101L);
        item.setProductName("成交商品快照");
        item.setPrice(1500L);
        item.setQuantity(3);
        item.setAmount(4500L);
        item.setCreatedAt(order.getCreatedAt());
        item.setUpdatedAt(order.getUpdatedAt());
        item.setVersion(0);

        // Act
        int orderRows = orderMapper.insert(order);
        int itemRows = orderItemMapper.insert(item);
        OrderPO savedOrder = orderMapper.selectById(order.getId());
        List<OrderItemPO> savedItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItemPO>().eq(OrderItemPO::getOrderNo, order.getOrderNo()));

        // Assert
        assertEquals(1, orderRows);
        assertEquals(1, itemRows);
        assertNotNull(order.getId());
        assertNotNull(item.getId());
        assertEquals(order, savedOrder);
        assertEquals(List.of(item), savedItems);
        assertEquals(100L, savedOrder.getAccountId());
        assertEquals(23L, savedOrder.getBuyerId());
    }

    @Test
    void shouldPersistPaymentWithNullableIdempotentKey() {
        // Arrange
        PaymentPO payment = new PaymentPO();
        payment.setPaymentNo("PAY-MAPPING");
        payment.setOrderNo("ORD-MAPPING");
        payment.setAmount(4500L);
        payment.setStatus("INIT");
        payment.setCreatedAt(1798000000000L);
        payment.setUpdatedAt(1798000001000L);
        payment.setVersion(0);

        // Act
        int rows = paymentMapper.insert(payment);
        PaymentPO saved = paymentMapper.selectById(payment.getId());

        // Assert
        assertEquals(1, rows);
        assertNotNull(payment.getId());
        assertEquals(payment, saved);
    }

    @Test
    void shouldInitializeDatabaseDefaults() {
        // Arrange
        jdbcTemplate.update("INSERT INTO orders (order_no, account_id, buyer_id, amount) VALUES (?, ?, ?, ?)",
                "ORD-DEFAULT", 100L, 23L, 4500L);
        jdbcTemplate.update("INSERT INTO payment (payment_no, order_no, amount) VALUES (?, ?, ?)",
                "PAY-DEFAULT", "ORD-DEFAULT", 4500L);

        // Act
        OrderPO order = orderMapper.selectOne(
                new LambdaQueryWrapper<OrderPO>().eq(OrderPO::getOrderNo, "ORD-DEFAULT"));
        PaymentPO payment = paymentMapper.selectOne(
                new LambdaQueryWrapper<PaymentPO>().eq(PaymentPO::getPaymentNo, "PAY-DEFAULT"));

        // Assert
        assertEquals("CREATED", order.getStatus());
        assertEquals("NONE", order.getStockRestoreStatus());
        assertEquals(0, order.getVersion());
        assertEquals("INIT", payment.getStatus());
        assertEquals(0, payment.getVersion());
    }

    @ParameterizedTest
    @CsvSource({"PAY-UNIQUE, ORD-SECOND", "PAY-SECOND, ORD-UNIQUE"})
    void shouldEnforceUniquePaymentAndOrderNumbers(String paymentNo, String orderNo) {
        // Arrange
        jdbcTemplate.update("INSERT INTO payment (payment_no, order_no, amount) VALUES (?, ?, ?)",
                "PAY-UNIQUE", "ORD-UNIQUE", 4500L);

        // Act
        DuplicateKeyException exception = assertThrows(DuplicateKeyException.class,
                () -> jdbcTemplate.update("INSERT INTO payment (payment_no, order_no, amount) VALUES (?, ?, ?)",
                        paymentNo, orderNo, 4500L));

        // Assert
        assertNotNull(exception.getCause());
        assertEquals(1L, paymentMapper.selectCount(new LambdaQueryWrapper<PaymentPO>()));
    }

    @Test
    void shouldEnforceUniqueOrderNumber() {
        // Arrange
        jdbcTemplate.update("INSERT INTO orders (order_no, account_id, buyer_id, amount) VALUES (?, ?, ?, ?)",
                "ORD-UNIQUE", 100L, 23L, 4500L);

        // Act
        DuplicateKeyException exception = assertThrows(DuplicateKeyException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO orders (order_no, account_id, buyer_id, amount) VALUES (?, ?, ?, ?)",
                        "ORD-UNIQUE", 101L, 24L, 4500L));

        // Assert
        assertNotNull(exception.getCause());
        assertEquals(1L, orderMapper.selectCount(new LambdaQueryWrapper<OrderPO>()));
    }

    @Test
    void shouldRequireAccountOwnership() {
        // Arrange
        String sql = "INSERT INTO orders (order_no, buyer_id, amount) VALUES (?, ?, ?)";

        // Act
        DataIntegrityViolationException exception = assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(sql, "ORD-NO-ACCOUNT", 23L, 4500L));

        // Assert
        assertNotNull(exception.getCause());
        assertEquals(0L, orderMapper.selectCount(new LambdaQueryWrapper<OrderPO>()));
    }
}
