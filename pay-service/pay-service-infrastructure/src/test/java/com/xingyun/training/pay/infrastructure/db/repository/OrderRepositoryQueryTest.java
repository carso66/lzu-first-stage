package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 通过交互验证空页不读明细、多订单只发一次明细查询，防止N+1。
 * @author 郭子杰
 * @date 2026-12-25
 */
@SuppressWarnings({"unchecked", "rawtypes"})
class OrderRepositoryQueryTest {

    private OrderMapper orders;
    private OrderItemMapper items;
    private OrderRepositoryImpl repository;

    @BeforeEach
    void setup() {
        orders = mock(OrderMapper.class);
        items = mock(OrderItemMapper.class);
        repository = new OrderRepositoryImpl(orders, items);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 5})
    void emptyAndOutOfRangePagesNeverQueryDetails(long total) {
        // Arrange
        Page<OrderPO> rows = new Page<>(9, 10);
        rows.setRecords(List.of());
        rows.setTotal(total);
        when(orders.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(rows);

        // Act
        PageResult<Order> result = repository.page(20L, 9, 10, null);

        // Assert
        assertTrue(result.getList().isEmpty());
        assertEquals(total, result.getTotal());
        verifyNoInteractions(items);
    }

    @Test
    void pageReadsAllItemsOnceAndGroupsByOrderNumber() {
        // Arrange
        OrderPO first = order("PAGE-A");
        OrderPO second = order("PAGE-B");
        Page<OrderPO> rows = new Page<>(1, 10);
        rows.setRecords(List.of(first, second));
        rows.setTotal(2);
        when(orders.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(rows);
        when(items.selectList(any(Wrapper.class))).thenReturn(List.of(item("PAGE-B", 102L), item("PAGE-A", 101L)));

        // Act
        PageResult<Order> result = repository.page(20L, 1, 10, null);

        // Assert
        assertEquals(101L, result.getList().get(0).getItems().getFirst().getSkuId());
        assertEquals(102L, result.getList().get(1).getItems().getFirst().getSkuId());
        verify(items, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void missingOrderNeverQueriesDetails() {
        assertTrue(repository.findByOrderNo("MISSING").isEmpty());
        verifyNoInteractions(items);
    }

    @Test
    void invalidBuyerAndPaginationAreRejectedBeforeQuery() {
        assertThrows(BizException.class, () -> repository.page(null, 1, 10, null));
        assertThrows(BizException.class, () -> repository.page(0L, 1, 10, null));
        assertThrows(BizException.class, () -> repository.page(20L, 0, 10, null));
        assertThrows(BizException.class, () -> repository.page(20L, 1, 101, null));
        verifyNoInteractions(orders, items);
    }

    private OrderPO order(String orderNo) {
        OrderPO po = new OrderPO();
        po.setOrderNo(orderNo);
        po.setStatus("CREATED");
        return po;
    }

    private OrderItemPO item(String orderNo, Long skuId) {
        OrderItemPO po = new OrderItemPO();
        po.setOrderNo(orderNo);
        po.setSkuId(skuId);
        return po;
    }
}
