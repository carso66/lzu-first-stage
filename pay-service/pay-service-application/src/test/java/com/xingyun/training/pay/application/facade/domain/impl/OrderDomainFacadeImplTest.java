package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证订单门面保留归属和快照，按条件更新结果推进状态。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class OrderDomainFacadeImplTest {

    private static final String ORDER_NO = "ORD-TEST";
    private static final long ACCOUNT_ID = 100L;

    @Mock
    private OrderRepository repository;
    @Mock
    private ProductAbilityProvider productAbilityProvider;
    @Mock
    private ProductAbility productAbility;
    @InjectMocks
    private OrderDomainFacadeImpl facade;

    @Test
    void readsLocalSnapshotForDetailAndPage() {
        // Arrange
        Order order = createdOrder();
        OrderItem item = new OrderItem();
        item.setProductName("成交时的名称");
        item.setPrice(2000L);
        order.setItems(List.of(item));
        PageResult<Order> result = PageResult.of(List.of(order), 1, 1, 10);
        when(repository.findByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(Optional.of(order));
        when(repository.page(ACCOUNT_ID, 1, 10, OrderStatusEnum.CREATED)).thenReturn(result);

        // Act
        Order detail = facade.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
        PageResult<Order> page = facade.page(ACCOUNT_ID, 1, 10, OrderStatusEnum.CREATED);

        // Assert
        assertEquals("成交时的名称", detail.getItems().getFirst().getProductName());
        assertEquals(2000L, page.getList().getFirst().getItems().getFirst().getPrice());
        assertEquals(1L, page.getTotal());
        verify(repository).findByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
        verify(repository).page(ACCOUNT_ID, 1, 10, OrderStatusEnum.CREATED);
        verifyNoInteractions(productAbilityProvider);
    }

    @Test
    void rejectsMissingOrderOnAllRequiredReads() {
        // Arrange
        when(repository.findByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(Optional.empty());
        when(repository.findByOrderNoAndAccountIdForUpdate(ORDER_NO, ACCOUNT_ID)).thenReturn(Optional.empty());
        when(repository.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.empty());

        // Act
        BizException detail = assertThrows(BizException.class,
                () -> facade.getByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID));
        BizException buyerLock = assertThrows(BizException.class,
                () -> facade.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID));
        BizException callbackLock = assertThrows(BizException.class, () -> facade.lockByOrderNo(ORDER_NO));

        // Assert
        assertEquals(PayServiceErrorCode.ORDER_NOT_FOUND, detail.getErrorCode());
        assertEquals(PayServiceErrorCode.ORDER_NOT_FOUND, buyerLock.getErrorCode());
        assertEquals(PayServiceErrorCode.ORDER_NOT_FOUND, callbackLock.getErrorCode());
        verify(repository).findByOrderNoAndAccountIdForUpdate(ORDER_NO, ACCOUNT_ID);
        verify(repository).findByOrderNoForUpdate(ORDER_NO);
    }

    @Test
    void delegatesSkuLookupToProductAbility() {
        // Arrange
        List<Long> ids = List.of(11L);
        Map<Long, SkuInfo> skus = Map.of(11L, new SkuInfo());
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(productAbility.getSkus(ids)).thenReturn(skus);

        // Act
        Map<Long, SkuInfo> result = facade.getSkus(ids);

        // Assert
        assertSame(skus, result);
        verify(productAbility).getSkus(ids);
        verifyNoInteractions(repository);
    }

    @Test
    void updatesStateAndTimestampAfterCancelling() {
        // Arrange
        Order order = createdOrder();
        when(repository.cancel(eq(ORDER_NO), eq(ACCOUNT_ID), anyLong())).thenReturn(1);
        ArgumentCaptor<Long> timestamp = ArgumentCaptor.forClass(Long.class);

        // Act
        facade.cancel(order);

        // Assert
        verify(repository).cancel(eq(ORDER_NO), eq(ACCOUNT_ID), timestamp.capture());
        assertEquals(OrderStatusEnum.CANCELLED, order.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.PENDING, order.getOrderInfo().getStockRestoreStatus());
        assertEquals(timestamp.getValue(), order.getUpdatedAt());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void keepsOrderUnchangedWhenPaidUpdateDoesNotAffectOneRow(int affectedRows) {
        // Arrange
        Order order = createdOrder();
        when(repository.markPaid(eq(ORDER_NO), anyLong())).thenReturn(affectedRows);

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.markPaid(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, error.getErrorCode());
        assertEquals(OrderStatusEnum.CREATED, order.getOrderInfo().getStatus());
        assertEquals(1L, order.getUpdatedAt());
        verify(repository).markPaid(eq(ORDER_NO), anyLong());
    }

    @Test
    void rejectsStockRestoreConfirmationWhenUpdateLosesCondition() {
        // Arrange
        when(repository.markStockRestored(eq(ORDER_NO), eq(ACCOUNT_ID), anyLong())).thenReturn(0);

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.markStockRestored(ORDER_NO, ACCOUNT_ID));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, error.getErrorCode());
        verify(repository).markStockRestored(eq(ORDER_NO), eq(ACCOUNT_ID), anyLong());
    }

    @Test
    void rejectsInvalidPageAndTerminalOrderWithoutWriting() {
        // Arrange
        Order order = createdOrder();
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);

        // Act
        BizException page = assertThrows(BizException.class, () -> facade.page(ACCOUNT_ID, 0, 10, null));
        BizException cancel = assertThrows(BizException.class, () -> facade.cancel(order));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, page.getErrorCode());
        assertEquals(PayServiceErrorCode.INVALID_STATUS, cancel.getErrorCode());
        verifyNoInteractions(repository);
    }

    private Order createdOrder() {
        Order order = new Order();
        order.getOrderInfo().setOrderNo(ORDER_NO);
        order.getOrderInfo().setAccountId(ACCOUNT_ID);
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        order.getOrderInfo().setStockRestoreStatus(StockRestoreStatusEnum.NONE);
        order.setUpdatedAt(1L);
        return order;
    }
}
