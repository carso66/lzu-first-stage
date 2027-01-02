package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 订单查询门面单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderQueryFacadeImplTest {

    private final OrderDomainFacade orderDomainFacade = mock(OrderDomainFacade.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderQueryFacadeImpl facade = new OrderQueryFacadeImpl(orderDomainFacade, orderRepository);

    @BeforeEach
    void setUp() {
        UserContext.set(new LoginUser(1L, 100L, "BUYER", "测试买家"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void detail_shouldReturnResponse() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setBuyerId(100L);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(1000L);
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);

        OrderResponse response = facade.detail("O001");

        assertEquals("O001", response.getOrderNo());
        assertEquals(OrderStatus.CREATED.name(), response.getStatus());
    }

    @Test
    void detail_shouldForbidWhenNotOwner() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setBuyerId(999L);
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);

        BizException ex = assertThrows(BizException.class, () -> facade.detail("O001"));

        assertEquals(PayServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void page_shouldClampSizeAndParseStatus() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setBuyerId(100L);
        order.setStatus(OrderStatus.CREATED);
        PageResult<Order> result = PageResult.of(List.of(order), 1L, 1, 100);
        when(orderRepository.page(eq(100L), eq(1), eq(100), eq(OrderStatus.CREATED))).thenReturn(result);

        PageResult<OrderResponse> page = facade.page(1, 999, "CREATED");

        assertEquals(100, page.getSize());
        assertEquals(1, page.getList().size());
        assertEquals("O001", page.getList().get(0).getOrderNo());
        verify(orderRepository).page(100L, 1, 100, OrderStatus.CREATED);
    }
}
