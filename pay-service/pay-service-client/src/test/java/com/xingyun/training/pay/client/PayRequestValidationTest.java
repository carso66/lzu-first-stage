package com.xingyun.training.pay.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.client.domain.request.order.CancelOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderDetailRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderPageRequest;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.request.payment.MockPaymentSuccessRequest;
import com.xingyun.training.pay.client.domain.request.payment.PaymentDetailRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 请求边界验证：真实 Bean Validation 处理嵌套、空元素及枚举输入。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
class PayRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void acceptsMultiSkuAndLeavesDuplicateMergingToApplication() {
        CreateOrderRequest request = order(item(101L, 2), item(102L, 1), item(101L, 1));
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsMissingEmptyAndNullElementLists() {
        assertFalse(validator.validate(new CreateOrderRequest()).isEmpty());
        assertFalse(validator.validate(order()).isEmpty());
        assertFalse(validator.validate(order((OrderItemRequest) null)).isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void cascadesIntoInvalidQuantity(Integer quantity) {
        CreateOrderRequest request = order(item(101L, quantity));
        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("items[0].quantity")));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void cascadesIntoInvalidSku(Long skuId) {
        CreateOrderRequest request = order(item(skuId, 1));
        assertTrue(validator.validate(request).stream()
                .anyMatch(error -> error.getPropertyPath().toString().equals("items[0].skuId")));
    }

    @Test
    void defaultsMissingChannelToMockButRejectsExplicitNull() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        CreatePaymentRequest omitted = mapper.readValue("{\"orderNo\":\"ORDER001\"}", CreatePaymentRequest.class);
        CreatePaymentRequest explicitNull = mapper.readValue(
                "{\"orderNo\":\"ORDER001\",\"channel\":null}", CreatePaymentRequest.class);

        assertEquals("MOCK", omitted.getChannel());
        assertTrue(validator.validate(omitted).isEmpty());
        assertFalse(validator.validate(explicitNull).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "mock", "WECHAT", " MOCK "})
    void rejectsUnsupportedChannel(String channel) {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo("ORDER001");
        request.setChannel(channel);
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsDefaultPageAndOptionalStatus() {
        OrderPageRequest request = new OrderPageRequest();
        assertEquals(1, request.getPage());
        assertEquals(10, request.getSize());
        assertTrue(validator.validate(request).isEmpty());
        for (String status : List.of("CREATED", "PAID", "CANCELLED")) {
            request.setStatus(status);
            assertTrue(validator.validate(request).isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "paid", "UNKNOWN"})
    void rejectsInvalidStatusFilter(String status) {
        OrderPageRequest request = new OrderPageRequest();
        request.setStatus(status);
        assertFalse(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsInvalidPage(Integer page) {
        OrderPageRequest request = new OrderPageRequest();
        request.setPage(page);
        assertFalse(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1, 101})
    void rejectsUnboundedPageSize(Integer size) {
        OrderPageRequest request = new OrderPageRequest();
        request.setSize(size);
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsMaximumPageSize() {
        OrderPageRequest request = new OrderPageRequest();
        request.setSize(100);
        assertTrue(validator.validate(request).isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"})
    void validatesEveryBusinessNumberRequest(String number) {
        OrderDetailRequest detail = new OrderDetailRequest();
        detail.setOrderNo(number);
        CancelOrderRequest cancel = new CancelOrderRequest();
        cancel.setOrderNo(number);
        CreatePaymentRequest create = new CreatePaymentRequest();
        create.setOrderNo(number);
        PaymentDetailRequest payment = new PaymentDetailRequest();
        payment.setPaymentNo(number);
        MockPaymentSuccessRequest success = new MockPaymentSuccessRequest();
        success.setPaymentNo(number);

        for (Object request : List.of(detail, cancel, create, payment, success)) {
            assertFalse(validator.validate(request).isEmpty());
        }
    }

    private static OrderItemRequest item(Long skuId, Integer quantity) {
        OrderItemRequest request = new OrderItemRequest();
        request.setSkuId(skuId);
        request.setQuantity(quantity);
        return request;
    }

    private static CreateOrderRequest order(OrderItemRequest... items) {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(Arrays.asList(items));
        return request;
    }
}
