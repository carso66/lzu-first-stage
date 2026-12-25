package com.xingyun.training.pay.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderPageRequest;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.client.facade.OrderFacade;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.common.domain.dto.OrderItemDTO;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 包重构兼容性：固定七条路径和 JSON 字段，禁止向输入暴露身份与价格。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
class PayHttpContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void preservesSevenRoutesAndFacadeSignatures() throws Exception {
        assertArrayEquals(new String[]{"/api/orders"}, OrderFacade.class
                .getMethod("create", CreateOrderRequest.class).getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"/api/orders/{orderNo}"}, OrderFacade.class
                .getMethod("detail", String.class).getAnnotation(GetMapping.class).value());
        assertArrayEquals(new String[]{"/api/orders/page"}, OrderFacade.class
                .getMethod("page", int.class, int.class, String.class).getAnnotation(GetMapping.class).value());
        assertArrayEquals(new String[]{"/api/orders/{orderNo}/cancel"}, OrderFacade.class
                .getMethod("cancel", String.class).getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"/api/payments"}, PaymentFacade.class
                .getMethod("create", CreatePaymentRequest.class).getAnnotation(PostMapping.class).value());
        assertArrayEquals(new String[]{"/api/payments/{paymentNo}"}, PaymentFacade.class
                .getMethod("detail", String.class).getAnnotation(GetMapping.class).value());
        assertArrayEquals(new String[]{"/api/payments/{paymentNo}/mock-success"}, PaymentFacade.class
                .getMethod("mockSuccess", String.class).getAnnotation(PostMapping.class).value());
    }

    @Test
    void inputsHaveNoClientControlledIdentityOrPrice() {
        assertEquals(Set.of("items"), fields(mapper.valueToTree(new CreateOrderRequest())));
        assertEquals(Set.of("skuId", "quantity"), fields(mapper.valueToTree(new OrderItemRequest())));
        assertEquals(Set.of("orderNo", "channel"), fields(mapper.valueToTree(new CreatePaymentRequest())));
        assertEquals(Set.of("page", "size", "status"), fields(mapper.valueToTree(new OrderPageRequest())));
    }

    @Test
    void preservesResponseSnapshotShapeAndIntegerCents() {
        OrderItemDTO item = new OrderItemDTO();
        item.setSkuId(101L);
        item.setProductName("成交名称");
        item.setPrice(1000L);
        item.setQuantity(2);
        item.setAmount(2000L);
        OrderResponse order = new OrderResponse();
        order.setOrderNo("ORDER001");
        order.setAmount(2000L);
        order.setItems(List.of(item));

        JsonNode json = mapper.valueToTree(order);

        assertEquals(Set.of("orderNo", "buyerId", "status", "amount", "items", "createdAt"), fields(json));
        assertEquals(Set.of("skuId", "productName", "price", "quantity", "amount"), fields(json.get("items").get(0)));
        assertEquals(1000L, json.get("items").get(0).get("price").longValue());
        assertEquals(2000L, json.get("amount").longValue());
        assertEquals(Set.of("paymentNo", "orderNo", "amount", "status"),
                fields(mapper.valueToTree(new PaymentResponse())));
    }

    private Set<String> fields(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
