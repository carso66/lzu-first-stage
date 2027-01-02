package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.order.OrderItemResponseVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：OrderVOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderVOConverterTest {

    @Test
    void toVOShouldMapAllFields() {
        // Arrange
        OrderItemResponse item1 = new OrderItemResponse();
        item1.setSkuId(1L);
        item1.setProductName("苹果 500g");
        item1.setPrice(500L);
        item1.setQuantity(2);
        item1.setAmount(1000L);
        OrderItemResponse item2 = new OrderItemResponse();
        item2.setSkuId(2L);
        item2.setProductName("香蕉 1kg");
        item2.setPrice(300L);
        item2.setQuantity(3);
        item2.setAmount(900L);
        OrderResponse response = new OrderResponse();
        response.setOrderNo("O123");
        response.setBuyerId(100L);
        response.setStatus("CREATED");
        response.setAmount(1900L);
        response.setItems(List.of(item1, item2));
        response.setCreatedAt(1730000000000L);

        // Act
        OrderResponseVO vo = OrderVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals("O123", vo.getOrderNo());
        assertEquals(100L, vo.getBuyerId());
        assertEquals("CREATED", vo.getStatus());
        assertEquals(1900L, vo.getAmount());
        assertEquals(1730000000000L, vo.getCreatedAt());
        assertEquals(2, vo.getItems().size());
        assertEquals(1L, vo.getItems().get(0).getSkuId());
        assertEquals("苹果 500g", vo.getItems().get(0).getProductName());
        assertEquals(500L, vo.getItems().get(0).getPrice());
        assertEquals(2, vo.getItems().get(0).getQuantity());
        assertEquals(1000L, vo.getItems().get(0).getAmount());
        assertEquals(2L, vo.getItems().get(1).getSkuId());
    }

    @Test
    void toVOShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(OrderVOConverter.INSTANCE.toVO((OrderResponse) null));
    }

    @Test
    void toItemVOShouldMapAllFields() {
        // Arrange
        OrderItemResponse response = new OrderItemResponse();
        response.setSkuId(1L);
        response.setProductName("苹果 500g");
        response.setPrice(500L);
        response.setQuantity(2);
        response.setAmount(1000L);

        // Act
        OrderItemResponseVO vo = OrderVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals(1L, vo.getSkuId());
        assertEquals("苹果 500g", vo.getProductName());
        assertEquals(500L, vo.getPrice());
        assertEquals(2, vo.getQuantity());
        assertEquals(1000L, vo.getAmount());
    }

    @Test
    void toItemVOShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(OrderVOConverter.INSTANCE.toVO((OrderItemResponse) null));
    }
}
