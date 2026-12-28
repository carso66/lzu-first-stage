package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.model.BaseEntity;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 无Spring容器验证生成的转换器，覆盖全部业务字段、父类字段及状态边界。
 * @author 郭子杰
 * @date 2026-12-25
 */
class PayPOConverterTest {

    @Test
    void nullObjectsStayNull() {
        assertNull(OrderPOConverter.INSTANCE.toPO(null));
        assertNull(OrderPOConverter.INSTANCE.toDomain(null));
        assertNull(OrderItemPOConverter.INSTANCE.toPO(null));
        assertNull(OrderItemPOConverter.INSTANCE.toDomain(null));
        assertNull(PaymentPOConverter.INSTANCE.toPO(null));
        assertNull(PaymentPOConverter.INSTANCE.toDomain(null));
    }

    @ParameterizedTest
    @EnumSource(OrderStatusEnum.class)
    void roundTripsEveryOrderStateAndMainRecordField(OrderStatusEnum status) {
        // Arrange
        Order order = new Order();
        common(order);
        order.setOrderNo("CONVERT-ORDER");
        order.setBuyerId(72L);
        order.setStatus(status);
        order.setAmount(4500L);
        order.setItems(List.of(new OrderItem()));

        // Act
        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);
        Order restored = OrderPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(status.name(), po.getStatus());
        assertThat(restored).usingRecursiveComparison().ignoringFields("items").isEqualTo(order);
        assertNull(restored.getItems());
    }

    @ParameterizedTest
    @EnumSource(PaymentStatusEnum.class)
    void roundTripsEveryPaymentStateAndField(PaymentStatusEnum status) {
        // Arrange
        Payment payment = new Payment();
        common(payment);
        payment.setPaymentNo("CONVERT-PAY");
        payment.setOrderNo("CONVERT-ORDER");
        payment.setAmount(4500L);
        payment.setStatus(status);
        payment.setIdempotentKey("TRACE-KEY");

        // Act
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        Payment restored = PaymentPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(status.name(), po.getStatus());
        assertThat(restored).usingRecursiveComparison().isEqualTo(payment);
    }

    @Test
    void roundTripsAllSnapshotFieldsAndLeavesOrderNumberToRepository() {
        // Arrange
        OrderItem item = new OrderItem();
        common(item);
        item.setSkuId(101L);
        item.setProductName("下单名称快照");
        item.setPrice(1000L);
        item.setQuantity(2);
        item.setAmount(2000L);
        item.setDeductRequestId("CONVERT-ORDER-SKU101");

        // Act
        OrderItemPO po = OrderItemPOConverter.INSTANCE.toPO(item);
        po.setOrderNo("CONVERT-ORDER");
        OrderItem restored = OrderItemPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertThat(restored).usingRecursiveComparison().isEqualTo(item);
    }

    @Test
    void nullableStatesStayNullForPureConversion() {
        assertNull(OrderPOConverter.INSTANCE.fromStatus(null));
        assertNull(OrderPOConverter.INSTANCE.toStatus(null));
        assertNull(PaymentPOConverter.INSTANCE.fromStatus(null));
        assertNull(PaymentPOConverter.INSTANCE.toStatus(null));
        assertNull(OrderPOConverter.INSTANCE.toDomain(new OrderPO()).getStatus());
        assertNull(PaymentPOConverter.INSTANCE.toDomain(new PaymentPO()).getStatus());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "UNKNOWN", "paid"})
    void corruptDatabaseStatesBecomeInternalErrors(String value) {
        OrderPO order = new OrderPO();
        order.setStatus(value);
        PaymentPO payment = new PaymentPO();
        payment.setStatus(value);

        BizException orderError = assertThrows(BizException.class, () -> OrderPOConverter.INSTANCE.toDomain(order));
        BizException paymentError = assertThrows(BizException.class, () -> PaymentPOConverter.INSTANCE.toDomain(payment));

        assertEquals(500, orderError.getCode());
        assertEquals(500, paymentError.getCode());
        assertThat(orderError).hasCauseInstanceOf(IllegalArgumentException.class);
        assertThat(paymentError).hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void legacyNullDeductionIdIsNotInvented() {
        OrderItemPO legacy = new OrderItemPO();
        legacy.setOrderNo("LEGACY");
        OrderItem restored = OrderItemPOConverter.INSTANCE.toDomain(legacy);
        assertNull(restored.getDeductRequestId());
        assertNull(OrderItemPOConverter.INSTANCE.toPO(restored).getOrderNo());
    }

    private void common(BaseEntity entity) {
        entity.setId(34L);
        entity.setCreatedAt(1_798_000_000_123L);
        entity.setUpdatedAt(1_798_000_000_456L);
        entity.setVersion(8);
    }
}
