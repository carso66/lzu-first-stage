package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证运行期 MapStruct 生成的订单请求转换器只做原样复制：
 * 不补默认值、不替 Controller 校验，也不把 VO 的列表直接暴露给下游。
 */
class OrderRequestConverterTest {

    /** 主请求和每条明细的字段都应完整复制，且转换后的列表/明细应是独立对象。 */
    @Test
    void copiesOrderAndItemFieldsIntoIndependentInstances() {
        CreateOrderRequestVO source = new CreateOrderRequestVO();
        OrderItemRequestVO firstItem = orderItem(10L, 2);
        OrderItemRequestVO secondItem = orderItem(11L, 3);
        List<OrderItemRequestVO> sourceItems = new ArrayList<>(List.of(firstItem, secondItem));
        source.setItems(sourceItems);

        CreateOrderRequest target = OrderRequestConverter.INSTANCE.toRequest(source);

        assertEquals(2, target.getItems().size());
        OrderItemRequest first = target.getItems().get(0);
        OrderItemRequest second = target.getItems().get(1);
        assertEquals(10L, first.getSkuId());
        assertEquals(2, first.getQuantity());
        assertEquals(11L, second.getSkuId());
        assertEquals(3, second.getQuantity());

        // 转换器不能把源列表或源明细对象直接交给 client 层。
        assertNotSame(sourceItems, target.getItems());
        assertNotSame(firstItem, first);
        first.setQuantity(9);
        assertEquals(2, firstItem.getQuantity());
    }

    /** 转换器不承担业务校验：null 列表、null 明细元素和 null 字段都保持原样。 */
    @Test
    void preservesNullsInsteadOfDefaultingOrFiltering() {
        assertNull(OrderRequestConverter.INSTANCE.toRequest((CreateOrderRequestVO) null));
        assertNull(OrderRequestConverter.INSTANCE.toItemRequest((OrderItemRequestVO) null));

        CreateOrderRequestVO noItems = new CreateOrderRequestVO();
        assertNull(OrderRequestConverter.INSTANCE.toRequest(noItems).getItems());

        CreateOrderRequestVO invalidItems = new CreateOrderRequestVO();
        invalidItems.setItems(new ArrayList<>(Arrays.asList(null, new OrderItemRequestVO())));
        CreateOrderRequest target = OrderRequestConverter.INSTANCE.toRequest(invalidItems);

        assertEquals(2, target.getItems().size());
        assertNull(target.getItems().get(0));
        assertNull(target.getItems().get(1).getSkuId());
        assertNull(target.getItems().get(1).getQuantity());
    }

    private OrderItemRequestVO orderItem(Long skuId, Integer quantity) {
        OrderItemRequestVO item = new OrderItemRequestVO();
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        return item;
    }
}
