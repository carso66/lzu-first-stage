package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 验证服务端计价、商品快照和订单状态规则。
 * <p>W3 本轮第 9 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
class OrderDomainServiceTest {

    @Test
    void createsTwoSnapshotsAndCalculatesTotalInCents() {
        // Arrange
        SkuInfo first = sku(101L, "商品 A", 1000L);
        SkuInfo second = sku(102L, "商品 B", 2500L);

        // Act
        OrderItem firstItem = OrderDomainService.createItemSnapshot(first, 2);
        OrderItem secondItem = OrderDomainService.createItemSnapshot(second, 1);
        Long total = OrderDomainService.calculateAmount(List.of(firstItem, secondItem));
        first.setProductName("改名");
        first.setPrice(1500L);

        // Assert
        assertEquals(101L, firstItem.getSkuId());
        assertEquals("商品 A", firstItem.getProductName());
        assertEquals(1000L, firstItem.getPrice());
        assertEquals(2, firstItem.getQuantity());
        assertEquals(2000L, firstItem.getAmount());
        assertEquals(2500L, secondItem.getAmount());
        assertEquals(4500L, total);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsInvalidQuantity(Integer quantity) {
        // Arrange
        SkuInfo sku = sku(101L, "商品 A", 1000L);

        // Act
        BizException error = assertThrows(BizException.class,
                () -> OrderDomainService.createItemSnapshot(sku, quantity));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidServerPrice(Long price) {
        // Arrange
        SkuInfo sku = sku(101L, "商品 A", price);

        // Act
        BizException error = assertThrows(BizException.class, () -> OrderDomainService.createItemSnapshot(sku, 1));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }

    @Test
    void rejectsMissingOrUnavailableSkuAndMissingSnapshotName() {
        // Arrange
        SkuInfo unavailable = sku(101L, "商品 A", 1000L);
        unavailable.setStatus(SkuInfo.NOT_SALEABLE);
        SkuInfo unnamed = sku(102L, " ", 2500L);

        // Act
        BizException missing = assertThrows(BizException.class, () -> OrderDomainService.createItemSnapshot(null, 1));
        BizException offline = assertThrows(BizException.class, () -> OrderDomainService.createItemSnapshot(unavailable, 1));
        BizException invalidName = assertThrows(BizException.class, () -> OrderDomainService.createItemSnapshot(unnamed, 1));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missing.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), offline.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), invalidName.getCode());
    }

    @Test
    void rejectsAnEmptyListMissingItemOrMissingSubtotal() {
        // Arrange
        OrderItem incomplete = new OrderItem();

        // Act
        BizException empty = assertThrows(BizException.class, () -> OrderDomainService.calculateAmount(List.of()));
        BizException missing = assertThrows(BizException.class,
                () -> OrderDomainService.calculateAmount(Collections.singletonList(null)));
        BizException missingAmount = assertThrows(BizException.class,
                () -> OrderDomainService.calculateAmount(List.of(incomplete)));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), empty.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missing.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missingAmount.getCode());
    }

    @Test
    void rejectsOverflowInSubtotalAndTotal() {
        // Arrange
        SkuInfo mostExpensive = sku(101L, "商品 A", Long.MAX_VALUE);
        OrderItem maxAmount = OrderDomainService.createItemSnapshot(mostExpensive, 1);
        OrderItem another = OrderDomainService.createItemSnapshot(sku(102L, "商品 B", 1L), 1);

        // Act
        BizException subtotal = assertThrows(BizException.class,
                () -> OrderDomainService.createItemSnapshot(mostExpensive, 2));
        BizException total = assertThrows(BizException.class,
                () -> OrderDomainService.calculateAmount(List.of(maxAmount, another)));

        // Assert
        assertEquals(Long.MAX_VALUE, maxAmount.getAmount());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), subtotal.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), total.getCode());
    }

    @Test
    void permitsCreatedOrderWithoutChangingItsStatus() {
        // Arrange
        Order order = new Order();
        order.setStatus(OrderStatus.CREATED);

        // Act / Assert
        assertDoesNotThrow(() -> OrderDomainService.requirePayable(order));
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = OrderStatus.class, names = {"PAID", "CANCELLED"})
    void rejectsNonPayableOrderStatus(OrderStatus status) {
        // Arrange
        Order order = new Order();
        order.setStatus(status);

        // Act
        BizException error = assertThrows(BizException.class, () -> OrderDomainService.requirePayable(order));

        // Assert
        assertEquals(ErrorCode.INVALID_STATUS.getCode(), error.getCode());
        assertEquals(status, order.getStatus());
    }

    /** 生成来自服务端的可售 SKU。 */
    private static SkuInfo sku(Long id, String name, Long price) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(id);
        sku.setProductName(name);
        sku.setPrice(price);
        sku.setStatus(SkuInfo.SALEABLE);
        return sku;
    }
}
