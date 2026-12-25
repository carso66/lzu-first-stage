package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 订单读用例编排单测：聚焦当前买家过滤、状态过滤解析、分页参数校验顺序与字段映射。
 */
class OrderQueryFacadeImplTest {

    private static final String ORDER_NO = "ORD-1";

    private UserAbilityProvider userAbilityProvider;
    private UserAbility userAbility;
    private OrderDomainFacade orderDomainFacade;
    private OrderQueryFacadeImpl facade;

    @BeforeEach
    void setUp() {
        userAbilityProvider = mock(UserAbilityProvider.class);
        userAbility = mock(UserAbility.class);
        orderDomainFacade = mock(OrderDomainFacade.class);
        facade = new OrderQueryFacadeImpl(userAbilityProvider, orderDomainFacade);
    }

    @Test
    void detailMapsAllResponseFieldsIncludingItemSnapshots() {
        stubCurrentBuyer(7L);
        Order order = order(ORDER_NO, 7L, OrderStatus.PAID, 1900L);
        order.setCreatedAt(123456789L);
        order.setId(99L); // 内部持久化字段不应出现在响应契约中
        OrderItem first = item(10L, "棉T", 500L, 2, 1000L);
        OrderItem second = item(11L, "卫衣", 300L, 3, 900L);
        order.setItems(List.of(first, second));
        when(orderDomainFacade.getByOrderNo(ORDER_NO)).thenReturn(order);

        OrderResponse response = facade.detail(ORDER_NO);

        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(7L, response.getBuyerId());
        assertEquals("PAID", response.getStatus());
        assertEquals(1900L, response.getAmount());
        assertEquals(123456789L, response.getCreatedAt());
        assertEquals(2, response.getItems().size());
        assertEquals(10L, response.getItems().get(0).getSkuId());
        assertEquals("棉T", response.getItems().get(0).getProductName());
        assertEquals(500L, response.getItems().get(0).getPrice());
        assertEquals(2, response.getItems().get(0).getQuantity());
        assertEquals(1000L, response.getItems().get(0).getAmount());
        assertEquals(11L, response.getItems().get(1).getSkuId());
        verify(orderDomainFacade).getByOrderNo(ORDER_NO);
    }

    @Test
    void detailRejectsNonOwner() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 8L, OrderStatus.CREATED, 1900L));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(ORDER_NO));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(orderDomainFacade).getByOrderNo(ORDER_NO);
    }

    @Test
    void detailPropagatesOrderNotFound() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenThrow(new BizException(ErrorCode.ORDER_NOT_FOUND));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(ORDER_NO));

        assertEquals(ErrorCode.ORDER_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    void pagePassesCurrentBuyerPageAndParsedStatusThenMapsResult() {
        stubCurrentBuyer(7L);
        Order order = order(ORDER_NO, 7L, OrderStatus.PAID, 1900L);
        order.setItems(List.of(item(10L, "棉T", 500L, 2, 1000L)));
        when(orderDomainFacade.page(7L, 2, 10, OrderStatus.PAID))
                .thenReturn(PageResult.of(List.of(order), 21L, 2, 10));

        PageResult<OrderResponse> result = facade.page(2, 10, "PAID");

        assertNotNull(result.getList());
        assertEquals(1, result.getList().size());
        assertEquals(ORDER_NO, result.getList().get(0).getOrderNo());
        assertEquals("PAID", result.getList().get(0).getStatus());
        assertEquals(1, result.getList().get(0).getItems().size());
        assertEquals(21L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(10, result.getSize());
        verify(orderDomainFacade).page(7L, 2, 10, OrderStatus.PAID);
    }

    @Test
    void pageTreatsNullAndEmptyStatusAsNoFilterAndEmptyListAsEmptyPage() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.page(7L, 1, 10, null))
                .thenReturn(new PageResult<>(null, 0L, 1, 10));

        PageResult<OrderResponse> nullStatus = facade.page(1, 10, null);
        PageResult<OrderResponse> emptyStatus = facade.page(1, 10, "");

        assertTrue(nullStatus.getList().isEmpty());
        assertTrue(emptyStatus.getList().isEmpty());
        assertEquals(0L, nullStatus.getTotal());
        assertEquals(0L, emptyStatus.getTotal());
        verify(orderDomainFacade, times(2)).page(7L, 1, 10, null);
    }

    @Test
    void pageRejectsBadPaginationAndStatusBeforeAnyUserOrDomainCall() {
        assertParamError(() -> facade.page(0, 10, null));
        assertParamError(() -> facade.page(1, 0, null));
        assertParamError(() -> facade.page(1, 101, null));
        assertParamError(() -> facade.page(1, 10, " "));
        assertParamError(() -> facade.page(1, 10, "created"));
        assertParamError(() -> facade.page(1, 10, "UNKNOWN"));

        verifyNoInteractions(userAbilityProvider, userAbility, orderDomainFacade);
    }

    private void stubCurrentBuyer(long buyerId) {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setStatus(1);
        when(userAbility.currentBuyer()).thenReturn(buyer);
    }

    private static void assertParamError(org.junit.jupiter.api.function.Executable executable) {
        BizException exception = assertThrows(BizException.class, executable);
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private static Order order(String orderNo, long buyerId, OrderStatus status, long amount) {
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        order.setAmount(amount);
        return order;
    }

    private static OrderItem item(long skuId, String name, long price, int quantity, long amount) {
        OrderItem item = new OrderItem();
        item.setOrderNo(ORDER_NO);
        item.setSkuId(skuId);
        item.setProductName(name);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(amount);
        return item;
    }
}
