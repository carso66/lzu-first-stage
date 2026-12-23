package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证订单仓储的持久化顺序与空结果查询行为。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class OrderRepositoryImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @InjectMocks
    private OrderRepositoryImpl repository;

    @Test
    void shouldSkipItemsWhenOrderIsMissing() {
        // Arrange
        when(orderMapper.selectOne(any())).thenReturn(null);

        // Act
        boolean missing = repository.findByOrderNoAndAccountId("ORD-MISSING", 100L).isEmpty();

        // Assert
        assertTrue(missing);
        verify(orderMapper).selectOne(any());
        verifyNoInteractions(orderItemMapper);
    }

    @Test
    void shouldSkipItemsForAnEmptyPageAndRetainTotal() {
        // Arrange
        Page<OrderPO> emptyPage = new Page<>(3, 10, 12);
        when(orderMapper.selectPage(ArgumentMatchers.<Page<OrderPO>>any(), any())).thenReturn(emptyPage);

        // Act
        PageResult<Order> result = repository.page(100L, 3, 10, null);

        // Assert
        assertEquals(PageResult.of(List.of(), 12, 3, 10), result);
        verify(orderMapper).selectPage(ArgumentMatchers.<Page<OrderPO>>any(), any());
        verifyNoInteractions(orderItemMapper);
    }

    @Test
    void shouldRejectExistingItemBeforeInsertingAnything() {
        // Arrange
        Order order = new Order();
        OrderItem existingItem = new OrderItem();
        existingItem.setId(10L);
        order.setItems(List.of(new OrderItem(), existingItem));

        // Act
        BizException exception = assertThrows(BizException.class, () -> repository.save(order));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, exception.getErrorCode());
        assertNull(order.getId());
        verifyNoInteractions(orderMapper, orderItemMapper);
    }

    @Test
    void shouldLeaveDomainIdsUnsetWhenAnItemInsertFails() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setOrderNo("ORD-FAIL");
        OrderItem firstItem = new OrderItem();
        OrderItem secondItem = new OrderItem();
        order.setItems(List.of(firstItem, secondItem));
        when(orderMapper.insert(any(OrderPO.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, OrderPO.class).setId(11L);
            return 1;
        });
        when(orderItemMapper.insert(any(OrderItemPO.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, OrderItemPO.class).setId(12L);
            return 1;
        }).thenThrow(new DataIntegrityViolationException("test item failure"));

        // Act
        assertThrows(DataIntegrityViolationException.class, () -> repository.save(order));

        // Assert
        assertNull(order.getId());
        assertNull(firstItem.getId());
        assertNull(secondItem.getId());
        InOrder writes = inOrder(orderMapper, orderItemMapper);
        writes.verify(orderMapper).insert(any(OrderPO.class));
        writes.verify(orderItemMapper, times(2)).insert(any(OrderItemPO.class));
        writes.verifyNoMoreInteractions();
    }
}
