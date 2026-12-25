package com.xingyun.training.pay.infrastructure.repository.order;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 运行 MapStruct 编译生成的真实转换器，验证主表与明细字段逐一往返、枚举严格映射，
 * 不把损坏的数据库状态静默转换成业务状态。
 */
class OrderPOConverterTest {
    /** 订单所有状态和元数据都要无损往返；主表转换不携带明细，读取后由仓储组装。 */
    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void roundTripsMainFieldsAndStatusWithoutEmbeddedItems(OrderStatus status) {
        Order order = validOrder(status);
        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);

        assertEquals(70L, po.getId());
        assertEquals("ORD-70", po.getOrderNo());
        assertEquals(200L, po.getBuyerId());
        assertEquals(status.name(), po.getStatus());
        assertEquals(3998L, po.getAmount());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());

        Order restored = OrderPOConverter.INSTANCE.toDomain(po);
        Order expected = validOrder(status);
        expected.setItems(new ArrayList<>());
        assertEquals(expected, restored);
        assertTrue(restored.getItems().isEmpty());
    }

    /** 每次读取主表都返回相互独立的可写明细列表，仓储可以在其上进行组装。 */
    @Test
    void createsIndependentEmptyItemListsOnEachRead() {
        OrderPO po = OrderPOConverter.INSTANCE.toPO(validOrder(OrderStatus.CREATED));
        Order first = OrderPOConverter.INSTANCE.toDomain(po);
        Order second = OrderPOConverter.INSTANCE.toDomain(po);

        first.getItems().add(validItem("ORD-70"));

        assertNotSame(first.getItems(), second.getItems());
        assertTrue(second.getItems().isEmpty());
        assertTrue(first.getItems().size() == 1);
    }

    /** 明细的订单归属、商品快照、金额和持久化元数据全部原样往返，不裁剪商品名称空白。 */
    @Test
    void roundTripsEveryItemFieldIncludingSnapshotNameWhitespace() {
        OrderItem item = validItem("ORD-70");
        item.setProductName("  纯棉T恤  ");
        OrderItemPO po = OrderPOConverter.INSTANCE.toPO(item);

        assertEquals(11L, po.getId());
        assertEquals("ORD-70", po.getOrderNo());
        assertEquals(8L, po.getSkuId());
        assertEquals("  纯棉T恤  ", po.getProductName());
        assertEquals(1999L, po.getPrice());
        assertEquals(2, po.getQuantity());
        assertEquals(3998L, po.getAmount());
        assertEquals(1100L, po.getCreatedAt());
        assertEquals(1200L, po.getUpdatedAt());
        assertEquals(4, po.getVersion());
        assertEquals(item, OrderPOConverter.INSTANCE.toDomain(po));
    }

    /** MapStruct 对 null 源对象保持 null，不伪造空订单或执行虚构的默认状态。 */
    @Test
    void preservesNullObjects() {
        assertNull(OrderPOConverter.INSTANCE.toPO((Order) null));
        assertNull(OrderPOConverter.INSTANCE.toDomain((OrderPO) null));
        assertNull(OrderPOConverter.INSTANCE.toPO((OrderItem) null));
        assertNull(OrderPOConverter.INSTANCE.toDomain((OrderItemPO) null));
    }

    /** 缺失或未知数据库状态属于内部数据损坏，不能回落成 CREATED。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"created", "UNKNOWN", " PAID ", "CANCELLED "})
    void rejectsInvalidStoredStatus(String status) {
        OrderPO po = OrderPOConverter.INSTANCE.toPO(validOrder(OrderStatus.CREATED));
        po.setStatus(status);

        BizException error = assertThrows(BizException.class,
                () -> OrderPOConverter.INSTANCE.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 内部对象缺状态也不能依赖数据库默认值掩盖，写入前直接报内部错误。 */
    @Test
    void rejectsMissingDomainStatusWhenConvertingToPO() {
        Order order = validOrder(OrderStatus.CREATED);
        order.setStatus(null);

        BizException error = assertThrows(BizException.class,
                () -> OrderPOConverter.INSTANCE.toPO(order));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 构造满足聚合不变量、固定元数据的仓储测试夹具。 */
    private Order validOrder(OrderStatus status) {
        Order order = new Order();
        order.setId(70L);
        order.setOrderNo("ORD-70");
        order.setBuyerId(200L);
        order.setStatus(status);
        order.setAmount(3998L);
        order.setItems(List.of(validItem("ORD-70")));
        order.setCreatedAt(1000L);
        order.setUpdatedAt(2000L);
        order.setVersion(3);
        return order;
    }

    /** 单条明细金额 = 1999 × 2，其余字段也使用非默认值，便于发现漏映射。 */
    private OrderItem validItem(String orderNo) {
        OrderItem item = new OrderItem();
        item.setId(11L);
        item.setOrderNo(orderNo);
        item.setSkuId(8L);
        item.setProductName("纯棉T恤");
        item.setPrice(1999L);
        item.setQuantity(2);
        item.setAmount(3998L);
        item.setCreatedAt(1100L);
        item.setUpdatedAt(1200L);
        item.setVersion(4);
        return item;
    }
}
