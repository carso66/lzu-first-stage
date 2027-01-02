package com.xingyun.training.pay.infrastructure.db.repository;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 订单仓储集成测试（H2 内存库 + MyBatis-Plus，不 Mock 数据库）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest(classes = RepositoryTestConfiguration.class)
@Transactional
class OrderRepositoryImplTest {

    @Autowired
    private OrderRepository orderRepository;

    private Order newOrder(String orderNo) {
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(100L);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(5000L);
        OrderItem item = new OrderItem();
        item.setSkuId(200L);
        item.setProductName("iPhone 15");
        item.setPrice(5000L);
        item.setQuantity(1);
        item.setAmount(5000L);
        order.setItems(List.of(item));
        return order;
    }

    @Test
    void save_shouldCascadeInsertOrderAndItems() {
        Order saved = orderRepository.save(newOrder("O001"));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        assertEquals(1, saved.getItems().size());
        assertNotNull(saved.getItems().get(0).getId());
        assertEquals("O001", saved.getItems().get(0).getOrderNo());
    }

    @Test
    void findByOrderNo_shouldReturnOrderWithItems() {
        orderRepository.save(newOrder("O002"));

        Optional<Order> found = orderRepository.findByOrderNo("O002");

        assertTrue(found.isPresent());
        assertEquals("O002", found.get().getOrderNo());
        assertEquals(1, found.get().getItems().size());
        assertEquals("iPhone 15", found.get().getItems().get(0).getProductName());
    }

    @Test
    void findByOrderNo_shouldReturnEmptyWhenNotFound() {
        assertTrue(orderRepository.findByOrderNo("NOPE").isEmpty());
    }

    @Test
    void updateStatus_shouldReturnTrueWhenFromMatches() {
        orderRepository.save(newOrder("O003"));

        boolean updated = orderRepository.updateStatus("O003", OrderStatus.CREATED, OrderStatus.PAID);

        assertTrue(updated);
        assertEquals(OrderStatus.PAID, orderRepository.findByOrderNo("O003").get().getStatus());
    }

    @Test
    void updateStatus_shouldReturnFalseWhenFromMismatches() {
        orderRepository.save(newOrder("O004"));

        boolean updated = orderRepository.updateStatus("O004", OrderStatus.PAID, OrderStatus.CANCELLED);

        assertFalse(updated);
    }

    @Test
    void page_shouldReturnOrdersForBuyer() {
        orderRepository.save(newOrder("O005"));
        orderRepository.save(newOrder("O006"));

        PageResult<Order> result = orderRepository.page(100L, 1, 10, OrderStatus.CREATED);

        assertEquals(2, result.getTotal());
        assertEquals(2, result.getList().size());
        assertTrue(result.getList().stream().allMatch(o -> o.getBuyerId().equals(100L)));
    }

    @Test
    void page_shouldFilterByStatus() {
        orderRepository.save(newOrder("O007"));
        Order paid = newOrder("O008");
        paid.setStatus(OrderStatus.PAID);
        orderRepository.save(paid);

        PageResult<Order> result = orderRepository.page(100L, 1, 10, OrderStatus.PAID);

        assertEquals(1, result.getTotal());
        assertEquals("O008", result.getList().get(0).getOrderNo());
    }
}
