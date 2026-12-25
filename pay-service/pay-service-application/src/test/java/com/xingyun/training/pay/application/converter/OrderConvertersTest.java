package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 验证购买清单、订单聚合和分页响应的转换。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class OrderConvertersTest {

    @Test
    void mapsPurchaseItemsInOrder() {
        // Arrange
        OrderItemRequestVO first = new OrderItemRequestVO();
        first.setSkuId(101L);
        first.setQuantity(2);
        OrderItemRequestVO second = new OrderItemRequestVO();
        second.setSkuId(102L);
        second.setQuantity(1);
        CreateOrderRequestVO request = new CreateOrderRequestVO();
        request.setItems(List.of(first, second));

        // Act
        CreateOrderRequest result = OrderRequestConverter.INSTANCE.toRequest(request);

        // Assert
        assertEquals(List.of(101L, 102L), result.getItems().stream().map(OrderItemRequest::getSkuId).toList());
        assertEquals(List.of(2, 1), result.getItems().stream().map(OrderItemRequest::getQuantity).toList());
    }

    @Test
    void preservesMissingOrEmptyPurchaseInput() {
        // Arrange
        OrderRequestConverter converter = OrderRequestConverter.INSTANCE;
        CreateOrderRequestVO missingItems = new CreateOrderRequestVO();
        CreateOrderRequestVO emptyItems = new CreateOrderRequestVO();
        emptyItems.setItems(List.of());

        // Act
        CreateOrderRequest missing = converter.toRequest(null);
        CreateOrderRequest missingList = converter.toRequest(missingItems);
        CreateOrderRequest emptyList = converter.toRequest(emptyItems);
        OrderItemRequest missingItem = converter.toItemRequest(null);

        // Assert
        assertNull(missing);
        assertNull(missingList.getItems());
        assertTrue(emptyList.getItems().isEmpty());
        assertNull(missingItem);
    }

    @Test
    void mapsOrderSnapshotAndPageMetadata() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setOrderNo("ORD101");
        order.getOrderInfo().setBuyerId(23L);
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        order.getOrderInfo().setAmount(2000L);
        order.setCreatedAt(1798070400000L);
        OrderItem item = new OrderItem();
        item.setSkuId(101L);
        item.setProductName("纯棉短袖");
        item.setPrice(1000L);
        item.setQuantity(2);
        item.setAmount(2000L);
        order.setItems(List.of(item));

        // Act
        OrderResponse response = OrderConverter.INSTANCE.toResponse(order);
        PageResult<OrderResponseVO> page = OrderVOConverter.INSTANCE.toPageVO(PageResult.of(List.of(response), 5, 2, 3));

        // Assert
        assertEquals(5L, page.getTotal());
        assertEquals(2, page.getPage());
        assertEquals(3, page.getSize());
        assertEquals(1, page.getList().size());
        OrderResponseVO result = page.getList().getFirst();
        assertEquals("ORD101", result.getOrderNo());
        assertEquals(23L, result.getBuyerId());
        assertEquals("CREATED", result.getStatus());
        assertEquals(2000L, result.getAmount());
        assertEquals(1798070400000L, result.getCreatedAt());
        assertEquals(1, result.getItems().size());
        var snapshot = result.getItems().getFirst();
        assertEquals(101L, snapshot.getSkuId());
        assertEquals("纯棉短袖", snapshot.getProductName());
        assertEquals(1000L, snapshot.getPrice());
        assertEquals(2, snapshot.getQuantity());
        assertEquals(2000L, snapshot.getAmount());
    }

    @Test
    void mapsMissingOrderFieldsAndEmptyPage() {
        // Arrange
        Order order = new Order();
        order.setOrderInfo(null);
        order.setItems(null);
        OrderConverter domainConverter = OrderConverter.INSTANCE;
        OrderVOConverter voConverter = OrderVOConverter.INSTANCE;

        // Act
        OrderResponse missingOrder = domainConverter.toResponse(null);
        OrderResponse partial = domainConverter.toResponse(order);
        OrderResponseVO partialVO = voConverter.toVO(new OrderResponse());
        PageResult<OrderResponseVO> emptyPage = voConverter.toPageVO(PageResult.of(List.of(), 5, 6, 1));

        // Assert
        assertNull(missingOrder);
        assertNull(domainConverter.toItemResponse(null));
        assertNull(partial.getOrderNo());
        assertNull(partial.getBuyerId());
        assertNull(partial.getStatus());
        assertNull(partial.getAmount());
        assertTrue(partial.getItems().isEmpty());
        assertNull(partialVO.getItems());
        assertNull(voConverter.toVO(null));
        assertNull(voConverter.toItemVO(null));
        assertNull(voConverter.toPageVO(null));
        assertNull(voConverter.toOrderVOs(null));
        assertTrue(emptyPage.getList().isEmpty());
        assertEquals(5L, emptyPage.getTotal());
    }
}
