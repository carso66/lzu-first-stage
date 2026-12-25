package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.order.OrderItemResponseVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.PageResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证订单响应转换器只复制字段与分页元数据：
 * 不重新查询商品、不重算金额，也不让 VO 与 client 契约共享可变集合。
 */
class OrderVOConverterTest {

    /** 订单主字段、明细快照及分页元数据全部保持原值。 */
    @Test
    void copiesOrderItemsAndPageMetadata() {
        OrderResponse response = orderResponse("ORD-70", "PAID", 3998L,
                orderItem(10L, "  纯棉T恤  ", 1999L, 2, 3998L));

        OrderResponseVO vo = OrderVOConverter.INSTANCE.toVO(response);

        assertEquals("ORD-70", vo.getOrderNo());
        assertEquals(100L, vo.getBuyerId());
        assertEquals("PAID", vo.getStatus());
        assertEquals(3998L, vo.getAmount());
        assertEquals(1700000000000L, vo.getCreatedAt());
        assertEquals(1, vo.getItems().size());
        OrderItemResponseVO item = vo.getItems().get(0);
        assertEquals(10L, item.getSkuId());
        assertEquals("  纯棉T恤  ", item.getProductName());
        assertEquals(1999L, item.getPrice());
        assertEquals(2, item.getQuantity());
        assertEquals(3998L, item.getAmount());

        // 转换应产生新的列表与明细对象，而不是共享源响应中的引用。
        assertNotSame(response.getItems(), vo.getItems());
        assertNotSame(response.getItems().get(0), item);

        OrderResponse first = orderResponse("ORD-1", "CREATED", 500L, orderItem(10L, "T恤", 500L, 1, 500L));
        OrderResponse second = orderResponse("ORD-2", "PAID", 800L, orderItem(11L, "袜子", 400L, 2, 800L));
        PageResult<OrderResponse> page = PageResult.of(new ArrayList<>(List.of(first, second)), 2L, 3, 10);

        PageResult<OrderResponseVO> pageVO = OrderVOConverter.INSTANCE.toVOPage(page);

        assertEquals(2L, pageVO.getTotal());
        assertEquals(3, pageVO.getPage());
        assertEquals(10, pageVO.getSize());
        assertEquals(2, pageVO.getList().size());
        assertEquals("ORD-1", pageVO.getList().get(0).getOrderNo());
        assertEquals("ORD-2", pageVO.getList().get(1).getOrderNo());
        assertNotSame(page.getList(), pageVO.getList());
    }

    /** 单条转换、整页转换和整对象缺失都遵循 MapStruct 的 null 语义，不伪造空订单。 */
    @Test
    void preservesNullsAndKeepsEmptyCollections() {
        assertNull(OrderVOConverter.INSTANCE.toVO((OrderResponse) null));
        assertNull(OrderVOConverter.INSTANCE.toItemVO((OrderItemResponse) null));
        assertNull(OrderVOConverter.INSTANCE.toVOPage(null));

        OrderResponse noItems = new OrderResponse();
        assertNull(OrderVOConverter.INSTANCE.toVO(noItems).getItems());

        OrderResponse emptyItems = new OrderResponse();
        emptyItems.setItems(new ArrayList<>());
        OrderResponseVO emptyVO = OrderVOConverter.INSTANCE.toVO(emptyItems);
        assertEquals(0, emptyVO.getItems().size());

        OrderResponse withNullElement = new OrderResponse();
        withNullElement.setItems(Arrays.asList(null, orderItem(10L, "T恤", 500L, 1, 500L)));
        OrderResponseVO withNullElementVO = OrderVOConverter.INSTANCE.toVO(withNullElement);
        assertNull(withNullElementVO.getItems().get(0));
        assertEquals("T恤", withNullElementVO.getItems().get(1).getProductName());

        PageResult<OrderResponse> nullListPage = new PageResult<>(null, 0L, 1, 10);
        assertNull(OrderVOConverter.INSTANCE.toVOPage(nullListPage).getList());
        assertEquals(0, OrderVOConverter.INSTANCE.toVOPage(PageResult.of(new ArrayList<>(), 0L, 1, 10))
                .getList().size());
    }

    /** 转换器不应基于单价与数量重算明细小计，也不应重算订单总额。 */
    @Test
    void copiesAmountsAsIsWithoutRecalculating() {
        OrderResponse response = orderResponse("ORD-MISMATCH", "CREATED", 123L,
                orderItem(10L, "T恤", 500L, 2, 456L));

        OrderResponseVO vo = OrderVOConverter.INSTANCE.toVO(response);

        assertEquals(123L, vo.getAmount());
        assertEquals(456L, vo.getItems().get(0).getAmount());
        assertTrue(vo.getItems().get(0).getAmount() != vo.getItems().get(0).getPrice()
                * vo.getItems().get(0).getQuantity());
        assertEquals("CREATED", vo.getStatus());
    }

    private OrderResponse orderResponse(String orderNo, String status, Long amount, OrderItemResponse item) {
        OrderResponse response = new OrderResponse();
        response.setOrderNo(orderNo);
        response.setBuyerId(100L);
        response.setStatus(status);
        response.setAmount(amount);
        response.setItems(new ArrayList<>(List.of(item)));
        response.setCreatedAt(1700000000000L);
        return response;
    }

    private OrderItemResponse orderItem(Long skuId, String productName, Long price, Integer quantity, Long amount) {
        OrderItemResponse item = new OrderItemResponse();
        item.setSkuId(skuId);
        item.setProductName(productName);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(amount);
        return item;
    }
}
