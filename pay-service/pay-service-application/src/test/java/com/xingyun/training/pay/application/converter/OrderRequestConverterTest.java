package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：OrderRequestConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderRequestConverterTest {

    @Test
    void toRequestShouldMapAllFields() {
        // Arrange
        OrderItemRequestVO item1 = new OrderItemRequestVO();
        item1.setSkuId(1L);
        item1.setQuantity(2);
        OrderItemRequestVO item2 = new OrderItemRequestVO();
        item2.setSkuId(2L);
        item2.setQuantity(3);
        CreateOrderRequestVO vo = new CreateOrderRequestVO();
        vo.setItems(List.of(item1, item2));

        // Act
        CreateOrderRequest request = OrderRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals(2, request.getItems().size());
        assertEquals(1L, request.getItems().get(0).getSkuId());
        assertEquals(2, request.getItems().get(0).getQuantity());
        assertEquals(2L, request.getItems().get(1).getSkuId());
        assertEquals(3, request.getItems().get(1).getQuantity());
    }

    @Test
    void toRequestShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(OrderRequestConverter.INSTANCE.toRequest((CreateOrderRequestVO) null));
    }

    @Test
    void toItemRequestShouldMapAllFields() {
        // Arrange
        OrderItemRequestVO vo = new OrderItemRequestVO();
        vo.setSkuId(1L);
        vo.setQuantity(5);

        // Act
        OrderItemRequest request = OrderRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals(1L, request.getSkuId());
        assertEquals(5, request.getQuantity());
    }

    @Test
    void toItemRequestShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(OrderRequestConverter.INSTANCE.toRequest((OrderItemRequestVO) null));
    }
}
