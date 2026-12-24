package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 订单领域规则的纯 JUnit 测试：不启动 Spring、不连接数据库。
 * 用例编号对应第 4 步设计文档 ODS-01～ODS-11。
 */
class OrderDomainServiceTest {

    @Test
    void acceptsEnabledBuyer() {
        assertDoesNotThrow(() -> OrderDomainService.assertBuyerEnabled(buyer(1)));
    }

    @Test
    void rejectsMissingOrDisabledBuyer() {
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertBuyerEnabled(null));
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertBuyerEnabled(buyer(0)));
        // 领域规则是严格的 status==1，不只放行约定的 0/1 两值。
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertBuyerEnabled(buyer(2)));
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertBuyerEnabled(buyer(null)));
    }

    @Test
    void allowsOwnerWhenBuyerMatches() {
        Order order = order(7L, OrderStatus.CREATED);
        assertDoesNotThrow(() -> OrderDomainService.assertOwner(order, 7L));
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    void rejectsOwnerWhenBuyerDiffersOrMissing() {
        Order order = order(7L, OrderStatus.CREATED);
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertOwner(order, 8L));
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertOwner(order, null));
        assertCode(ErrorCode.FORBIDDEN, () -> OrderDomainService.assertOwner(null, 7L));
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    void acceptsOnAndEnabledSkuEvenWhenStockOrSellableDiffer() {
        SkuInfo sku = sku("ON", 1);
        // stock 只是查询时快照，sellable 不是扣减结果；可售资格只由 productStatus/status 判定。
        sku.setStock(0);
        sku.setSellable(false);
        assertDoesNotThrow(() -> OrderDomainService.assertSkuPurchasable(sku));
    }

    @Test
    void rejectsMissingOrNonPurchasableSku() {
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(null));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku("OFF", 1)));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku("DRAFT", 1)));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku(null, 1)));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku("on", 1)));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku("ON", 0)));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.assertSkuPurchasable(sku("ON", null)));
    }

    @Test
    void createsOrderWithPricedSnapshotsForMultipleSkus() {
        OrderItem first = item(101L, "商品 A", 1000L, 2);
        OrderItem second = item(102L, "商品 B", 2500L, 1);
        // 来源里预先塞入的金额不可信，createOrder 必须按 price×quantity 重新计算。
        first.setAmount(999999L);

        Order order = OrderDomainService.createOrder("ORD-100", 7L, List.of(first, second));

        assertEquals("ORD-100", order.getOrderNo());
        assertEquals(7L, order.getBuyerId());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(4500L, order.getAmount());
        assertEquals(2, order.getItems().size());
        assertEquals("ORD-100", order.getItems().get(0).getOrderNo());
        assertEquals(101L, order.getItems().get(0).getSkuId());
        assertEquals("商品 A", order.getItems().get(0).getProductName());
        assertEquals(1000L, order.getItems().get(0).getPrice());
        assertEquals(2, order.getItems().get(0).getQuantity());
        assertEquals(2000L, order.getItems().get(0).getAmount());
        assertEquals("ORD-100", order.getItems().get(1).getOrderNo());
        assertEquals(2500L, order.getItems().get(1).getAmount());
        assertNotSame(first, order.getItems().get(0));
        assertNotSame(second, order.getItems().get(1));
    }

    @Test
    void allowsZeroPriceAndNameAtLengthLimit() {
        String name = "商".repeat(128);
        Order order = OrderDomainService.createOrder("ORD-101", 7L,
                List.of(item(101L, name, 0L, 1)));

        assertEquals(0L, order.getAmount());
        assertEquals(0L, order.getItems().get(0).getAmount());
        assertEquals(128, order.getItems().get(0).getProductName().length());
        assertEquals(name, order.getItems().get(0).getProductName());
    }

    @Test
    void rejectsMissingOrEmptyItems() {
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-102", 7L, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-102", 7L, List.of()));
    }

    @Test
    void rejectsNullItemAndInvalidSkuId() {
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-103", 7L, Collections.<OrderItem>singletonList(null)));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-103", 7L, List.of(item(null, "商品", 100L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-103", 7L, List.of(item(0L, "商品", 100L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-103", 7L, List.of(item(-1L, "商品", 100L, 1))));
    }

    @Test
    void rejectsDuplicateSkuId() {
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-104", 7L,
                List.of(item(101L, "商品 A", 100L, 1), item(101L, "商品 A", 200L, 1))));
    }

    @Test
    void rejectsInvalidQuantityPriceAndProductName() {
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "商品", 100L, null))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "商品", 100L, 0))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "商品", 100L, -1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "商品", null, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "商品", -1L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, null, 100L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "", 100L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L, List.of(item(101L, "   ", 100L, 1))));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("ORD-105", 7L,
                        List.of(item(101L, "商".repeat(129), 100L, 1))));
    }

    @Test
    void rejectsInvalidOrderNumberOrBuyerId() {
        List<OrderItem> validItems = List.of(item(101L, "商品", 100L, 1));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder(null, 7L, validItems));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("   ", 7L, validItems));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> OrderDomainService.createOrder("O".repeat(65), 7L, validItems));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-106", null, validItems));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-106", 0L, validItems));
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-106", -1L, validItems));
    }

    @Test
    void rejectsMultiplicationAndAdditionOverflow() {
        // 单条明细：Long.MAX_VALUE × 2 乘法溢出。
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-107", 7L,
                List.of(item(101L, "商品 A", Long.MAX_VALUE, 2))));
        // 两条明细各自不溢出，但金额相加溢出。
        assertCode(ErrorCode.PARAM_ERROR, () -> OrderDomainService.createOrder("ORD-107", 7L,
                List.of(item(101L, "商品 A", Long.MAX_VALUE, 1), item(102L, "商品 B", Long.MAX_VALUE, 1))));
    }

    @Test
    void isolatesOrderSnapshotsFromSourceItemsAndList() {
        List<OrderItem> source = new ArrayList<>(List.of(
                item(101L, "商品 A", 1000L, 2), item(102L, "商品 B", 2500L, 1)));
        Order order = OrderDomainService.createOrder("ORD-108", 7L, source);

        // 下单后来源对象再被改价/改数量/改名，以及来源列表被清空，订单快照都不能跟着变化。
        source.get(0).setPrice(1L);
        source.get(0).setQuantity(99);
        source.get(0).setProductName("新名称");
        source.clear();

        assertEquals(4500L, order.getAmount());
        assertEquals(2, order.getItems().size());
        assertEquals(101L, order.getItems().get(0).getSkuId());
        assertEquals("商品 A", order.getItems().get(0).getProductName());
        assertEquals(1000L, order.getItems().get(0).getPrice());
        assertEquals(2, order.getItems().get(0).getQuantity());
        assertEquals(2000L, order.getItems().get(0).getAmount());
        assertEquals(2500L, order.getItems().get(1).getAmount());
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void assertCanPayOnlyAllowsCreated(OrderStatus status) {
        Order order = order(7L, status);
        if (status == OrderStatus.CREATED) {
            assertDoesNotThrow(() -> OrderDomainService.assertCanPay(order));
        } else {
            assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanPay(order));
        }
        assertEquals(status, order.getStatus());
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void assertCanMarkPaidOnlyAllowsCreated(OrderStatus status) {
        Order order = order(7L, status);
        if (status == OrderStatus.CREATED) {
            assertDoesNotThrow(() -> OrderDomainService.assertCanMarkPaid(order));
        } else {
            assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanMarkPaid(order));
        }
        assertEquals(status, order.getStatus());
    }

    @Test
    void rejectsMissingOrderOrMissingStatusInGuards() {
        assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanPay(null));
        assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanMarkPaid(null));
        Order order = order(7L, null);
        assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanPay(order));
        assertCode(ErrorCode.INVALID_STATUS, () -> OrderDomainService.assertCanMarkPaid(order));
    }

    private static void assertCode(ErrorCode expected, Executable executable) {
        BizException exception = assertThrows(BizException.class, executable);
        assertEquals(expected.getCode(), exception.getCode());
    }

    private static BuyerInfo buyer(Integer status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(7L);
        buyer.setStatus(status);
        return buyer;
    }

    private static SkuInfo sku(String productStatus, Integer status) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(101L);
        sku.setProductId(201L);
        sku.setProductStatus(productStatus);
        sku.setStatus(status);
        sku.setStock(10);
        sku.setSellable(true);
        return sku;
    }

    private static OrderItem item(Long skuId, String productName, Long price, Integer quantity) {
        OrderItem item = new OrderItem();
        item.setSkuId(skuId);
        item.setProductName(productName);
        item.setPrice(price);
        item.setQuantity(quantity);
        return item;
    }

    private static Order order(Long buyerId, OrderStatus status) {
        Order order = new Order();
        order.setOrderNo("ORD-1");
        order.setBuyerId(buyerId);
        order.setStatus(status);
        return order;
    }
}
