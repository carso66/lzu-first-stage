package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单领域门面的纯单元测试：只验证仓储委托、Optional/业务码转换与事务边界标记，不启动 Spring。
 */
class OrderDomainFacadeImplTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderDomainFacadeImpl facade = new OrderDomainFacadeImpl(orderRepository);

    @Test
    void saveDelegatesAggregateToRepository() {
        Order order = new Order();
        when(orderRepository.save(order)).thenReturn(order);

        assertSame(order, facade.save(order));
        verify(orderRepository).save(order);
    }

    @Test
    void getByOrderNoReturnsLoadedAggregate() {
        Order order = new Order();
        when(orderRepository.findByOrderNo("ORD-1")).thenReturn(Optional.of(order));

        assertSame(order, facade.getByOrderNo("ORD-1"));
    }

    @Test
    void getByOrderNoConvertsEmptyToOrderNotFound() {
        when(orderRepository.findByOrderNo("ORD-NONE")).thenReturn(Optional.empty());

        BizException exception = assertThrows(BizException.class, () -> facade.getByOrderNo("ORD-NONE"));

        assertEquals(ErrorCode.ORDER_NOT_FOUND.getCode(), exception.getCode());
        verify(orderRepository).findByOrderNo("ORD-NONE");
    }

    @Test
    void findByOrderNoKeepsEmptyAndPresentSemantics() {
        Optional<Order> empty = Optional.empty();
        Order order = new Order();
        Optional<Order> present = Optional.of(order);
        when(orderRepository.findByOrderNo("ORD-NONE")).thenReturn(empty);
        when(orderRepository.findByOrderNo("ORD-1")).thenReturn(present);

        assertSame(empty, facade.findByOrderNo("ORD-NONE"));
        assertSame(present, facade.findByOrderNo("ORD-1"));
        assertSame(order, facade.findByOrderNo("ORD-1").orElseThrow());
    }

    @Test
    void pagePassesBuyerFiltersAndPaginationToRepository() {
        PageResult<Order> expected = PageResult.of(List.of(new Order()), 1L, 2, 10);
        when(orderRepository.page(7L, 2, 10, OrderStatus.PAID)).thenReturn(expected);

        assertSame(expected, facade.page(7L, 2, 10, OrderStatus.PAID));
        verify(orderRepository).page(7L, 2, 10, OrderStatus.PAID);
    }

    @Test
    void markPaidIfCreatedReturnsConditionalUpdateResult() {
        when(orderRepository.markPaidIfCreated("ORD-YES")).thenReturn(true);
        when(orderRepository.markPaidIfCreated("ORD-NO")).thenReturn(false);

        assertTrue(facade.markPaidIfCreated("ORD-YES"));
        assertFalse(facade.markPaidIfCreated("ORD-NO"));
    }

    /** D09-A：落单事务只放在 OrderCmdFacadeImpl.create，本门面 save 不得自行开事务。 */
    @Test
    void saveDoesNotDeclareTransactionBoundary() throws NoSuchMethodException {
        assertNull(OrderDomainFacadeImpl.class.getAnnotation(Transactional.class));
        assertNull(OrderDomainFacadeImpl.class.getMethod("save", Order.class).getAnnotation(Transactional.class));
    }
}
