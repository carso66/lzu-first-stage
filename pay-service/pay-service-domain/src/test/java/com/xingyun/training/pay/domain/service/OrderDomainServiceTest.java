package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证买家身份、订单计价快照和状态流转规则。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class OrderDomainServiceTest {

    @Test
    void markPaid() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);

        // Act
        OrderDomainService.markPaid(order);

        // Assert
        assertEquals(OrderStatusEnum.PAID, order.getOrderInfo().getStatus());
    }

    @Test
    void cancel() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);

        // Act
        OrderDomainService.cancel(order);

        // Assert
        assertEquals(OrderStatusEnum.CANCELLED, order.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.PENDING, order.getOrderInfo().getStockRestoreStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatusEnum.class, names = {"PAID", "CANCELLED"})
    void shouldRejectPaidTransitionFromTerminalState(OrderStatusEnum status) {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(status);

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.markPaid(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(status, order.getOrderInfo().getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatusEnum.class, names = {"PAID", "CANCELLED"})
    void shouldRejectCancelFromTerminalState(OrderStatusEnum status) {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(status);

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.cancel(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(status, order.getOrderInfo().getStatus());
    }

    @Test
    void shouldRejectIncompleteOrder() {
        // Arrange
        Order order = new Order();

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.markPaid(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(null, order.getOrderInfo().getStatus());
    }

    @Test
    void capturesServerPricesAndCreatesOrderForTheBuyer() {
        // Arrange
        BuyerInfo buyer = buyer(1, 1);
        SkuInfo first = sku(1000L, 2);
        SkuInfo second = sku(2500L, 3);
        second.setSkuId(12L);

        // Act
        OrderDomainService.assertBuyerCanOrder(100L, 23L, buyer);
        OrderItem firstItem = OrderDomainService.createItem(first, 2);
        OrderItem secondItem = OrderDomainService.createItem(second, 1);
        Order order = OrderDomainService.create("ORD-TEST", buyer, List.of(firstItem, secondItem));
        first.setProductName("新名称");
        first.setPrice(9000L);

        // Assert
        assertEquals("ORD-TEST", order.getOrderInfo().getOrderNo());
        assertEquals(100L, order.getOrderInfo().getAccountId());
        assertEquals(23L, order.getOrderInfo().getBuyerId());
        assertEquals(OrderStatusEnum.CREATED, order.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.NONE, order.getOrderInfo().getStockRestoreStatus());
        assertEquals(4500L, order.getOrderInfo().getAmount());
        assertEquals(2000L, order.getItems().getFirst().getAmount());
        assertEquals(2500L, order.getItems().getLast().getAmount());
        assertEquals("成交商品", order.getItems().getFirst().getProductName());
        assertEquals(1000L, order.getItems().getFirst().getPrice());
        assertEquals(2, order.getItems().getFirst().getQuantity());
        assertEquals(11L, order.getItems().getFirst().getSkuId());
    }

    @ParameterizedTest
    @CsvSource({"100,23,0,1", "100,23,1,0", "101,23,1,1", "100,24,1,1"})
    void rejectsDisabledOrMismatchedBuyer(long accountId, long buyerId, int accountStatus, int buyerStatus) {
        // Arrange
        BuyerInfo buyer = buyer(accountStatus, buyerStatus);

        // Act
        BizException error = assertThrows(BizException.class,
                () -> OrderDomainService.assertBuyerCanOrder(accountId, buyerId, buyer));

        // Assert
        assertEquals(PayServiceErrorCode.FORBIDDEN, error.getErrorCode());
    }

    @Test
    void rejectsUnavailableSkuInvalidQuantityAndInsufficientStock() {
        // Arrange
        SkuInfo enabled = sku(1000L, 1);
        SkuInfo disabled = sku(1000L, 1);
        disabled.setStatus(0);
        SkuInfo offShelf = sku(1000L, 1);
        offShelf.setProductStatus(SkuInfo.PRODUCT_NOT_ON_SHELF);

        // Act
        BizException zero = assertThrows(BizException.class, () -> OrderDomainService.createItem(enabled, 0));
        BizException missing = assertThrows(BizException.class, () -> OrderDomainService.createItem(null, 1));
        BizException inactive = assertThrows(BizException.class, () -> OrderDomainService.createItem(disabled, 1));
        BizException unavailable = assertThrows(BizException.class, () -> OrderDomainService.createItem(offShelf, 1));
        BizException insufficient = assertThrows(BizException.class, () -> OrderDomainService.createItem(enabled, 2));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, zero.getErrorCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, missing.getErrorCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, inactive.getErrorCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, unavailable.getErrorCode());
        assertEquals(PayServiceErrorCode.STOCK_NOT_ENOUGH, insufficient.getErrorCode());
    }

    @Test
    void rejectsOverflowInBothItemAndOrderTotal() {
        // Arrange
        SkuInfo expensive = sku(Long.MAX_VALUE, 2);
        BuyerInfo buyer = buyer(1, 1);
        OrderItem maximum = OrderDomainService.createItem(expensive, 1);
        OrderItem extra = OrderDomainService.createItem(sku(1L, 1), 1);

        // Act
        BizException item = assertThrows(BizException.class, () -> OrderDomainService.createItem(expensive, 2));
        BizException total = assertThrows(BizException.class,
                () -> OrderDomainService.create("ORD-OVERFLOW", buyer, List.of(maximum, extra)));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, item.getErrorCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, total.getErrorCode());
        assertEquals(Long.MAX_VALUE, maximum.getAmount());
    }

    @Test
    void rejectsEmptyOrderItems() {
        // Arrange
        BuyerInfo buyer = buyer(1, 1);

        // Act
        BizException error = assertThrows(BizException.class,
                () -> OrderDomainService.create("ORD-EMPTY", buyer, List.of()));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, error.getErrorCode());
    }

    @ParameterizedTest
    @CsvSource({"PAID,DUPLICATE_PAY", "CANCELLED,INVALID_STATUS"})
    void rejectsPaymentForTerminalOrders(OrderStatusEnum status, PayServiceErrorCode expected) {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(status);

        // Act
        BizException error = assertThrows(BizException.class, () -> OrderDomainService.assertPayable(order));

        // Assert
        assertEquals(expected, error.getErrorCode());
        assertEquals(status, order.getOrderInfo().getStatus());
    }

    private BuyerInfo buyer(int accountStatus, int buyerStatus) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setAccountId(100L);
        buyer.setBuyerId(23L);
        buyer.setAccountStatus(accountStatus);
        buyer.setStatus(buyerStatus);
        return buyer;
    }

    private SkuInfo sku(long price, int stock) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(11L);
        sku.setProductName("成交商品");
        sku.setPrice(price);
        sku.setStock(stock);
        sku.setStatus(1);
        sku.setProductStatus(SkuInfo.PRODUCT_ON_SHELF);
        return sku;
    }
}
