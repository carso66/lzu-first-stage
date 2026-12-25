package com.xingyun.training.pay.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.impl.OrderDomainFacadeImpl;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.service.TokenService;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 第 11 步：通过真实 Spring MVC、拦截器、Controller、MapStruct 转换、统一信封和 H2
 * 验证订单/支付六个 HTTP 接口的成功、失败与并发语义。
 *
 * <p>跨域能力（用户、商品）使用 Mockito 替身；本地应用层、领域层、事务代理和
 * MyBatis-Plus 持久化都使用生产实现。测试类不加 {@code @Transactional}，
 * 否则无法观察 HTTP 请求结束后事务是提交还是回滚。</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w3_http_integration_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000",
        "spring.datasource.hikari.maximum-pool-size=16",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "mybatis-plus.configuration.local-cache-scope=STATEMENT"
})
@AutoConfigureMockMvc
@Import(OrderPaymentHttpIntegrationTest.RejectingOrderDomainFacadeConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class OrderPaymentHttpIntegrationTest {

    private static final long BUYER_A_ACCOUNT_ID = 10L;
    private static final long BUYER_A_ID = 100L;
    private static final long BUYER_B_ACCOUNT_ID = 20L;
    private static final long BUYER_B_ID = 200L;
    private static final long DISABLED_BUYER_ACCOUNT_ID = 30L;
    private static final long DEPENDENCY_FAILURE_ACCOUNT_ID = 40L;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TokenService tokenService;
    @Autowired private RejectingOrderDomainFacade controllableOrderDomainFacade;

    @MockBean private UserAbilityProvider userAbilityProvider;
    @MockBean private ProductAbilityProvider productAbilityProvider;

    private UserAbility userAbility;
    private ProductAbility productAbility;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM order_item");
        jdbc.update("DELETE FROM orders");
        jdbc.update("DELETE FROM payment");
        controllableOrderDomainFacade.allowSave();
        controllableOrderDomainFacade.allowMarkPaid();
        UserContext.clear();

        userAbility = mock(UserAbility.class);
        productAbility = mock(ProductAbility.class);
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
        when(userAbility.currentBuyer()).thenAnswer(invocation -> currentBuyerFromUserContext());

        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 101L, 300L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "纯棉T恤"));
        when(productAbility.getProduct(101L)).thenReturn(product(101L, "袜子"));
        when(productAbility.deductStock(anyLong(), anyInt())).thenReturn(Boolean.TRUE);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
        controllableOrderDomainFacade.allowSave();
        controllableOrderDomainFacade.allowMarkPaid();
    }

    @Test
    void createOrderReturnsAllSnapshotsAndDetailDoesNotCallProductAgain() throws Exception {
        // 请求中额外放入 price/amount 字段，确认 VO 不会读取或信任客户端金额。
        MvcResult created = postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":2},{"skuId":11,"quantity":3}],
                 "price":1,"amount":1}
                """);
        JsonNode order = assertSuccess(created);

        String orderNo = order.path("orderNo").asText();
        assertTrue(orderNo.matches("ORD[0-9a-f]{32}"), "订单号应为 ORD + 32 位小写十六进制 UUID");
        assertEquals(BUYER_A_ID, order.path("buyerId").asLong());
        assertEquals("CREATED", order.path("status").asText());
        assertEquals(1900L, order.path("amount").asLong(), "金额必须按服务端价格快照计算");
        assertTrue(order.path("createdAt").asLong() > 0);

        JsonNode items = order.path("items");
        assertEquals(2, items.size());
        assertEquals(10L, items.get(0).path("skuId").asLong());
        assertEquals("纯棉T恤", items.get(0).path("productName").asText());
        assertEquals(500L, items.get(0).path("price").asLong());
        assertEquals(2, items.get(0).path("quantity").asInt());
        assertEquals(1000L, items.get(0).path("amount").asLong());
        assertEquals(11L, items.get(1).path("skuId").asLong());
        assertEquals("袜子", items.get(1).path("productName").asText());
        assertEquals(300L, items.get(1).path("price").asLong());
        assertEquals(3, items.get(1).path("quantity").asInt());
        assertEquals(900L, items.get(1).path("amount").asLong());

        verify(productAbility).deductStock(10L, 2);
        verify(productAbility).deductStock(11L, 3);
        assertOrderState(orderNo, "CREATED", 0);
        assertRowCount("order_item", 2);

        // 商品域后续改价/改名，订单详情必须仍返回下单快照，且不调用商品域。
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 9999L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "已改名商品"));
        clearInvocations(productAbility);

        JsonNode detail = assertSuccess(getJson("/api/orders/" + orderNo, tokenA()));
        assertEquals(orderNo, detail.path("orderNo").asText());
        assertEquals(order.path("createdAt").asLong(), detail.path("createdAt").asLong());
        assertEquals(1900L, detail.path("amount").asLong());
        assertEquals(500L, detail.path("items").get(0).path("price").asLong());
        assertEquals("纯棉T恤", detail.path("items").get(0).path("productName").asText());
        verifyNoInteractions(productAbility);
    }

    @Test
    void orderPageScopesToCurrentBuyerAndSupportsStatusFilter() throws Exception {
        String orderA1 = createDefaultOrder(tokenA());
        String orderB = createDefaultOrder(tokenB());
        String orderA2 = createDefaultOrder(tokenA());

        JsonNode pageA1 = assertSuccess(getJson("/api/orders/page?page=1&size=1", tokenA()));
        assertEquals(2, pageA1.path("total").asLong());
        assertEquals(1, pageA1.path("page").asInt());
        assertEquals(1, pageA1.path("size").asInt());
        assertEquals(1, pageA1.path("list").size());
        assertEquals(BUYER_A_ID, pageA1.path("list").get(0).path("buyerId").asLong());

        JsonNode pageA2 = assertSuccess(getJson("/api/orders/page?page=2&size=1", tokenA()));
        assertEquals(2, pageA2.path("total").asLong());
        assertEquals(1, pageA2.path("list").size());
        Set<String> aOrderNos = new HashSet<>();
        aOrderNos.add(pageA1.path("list").get(0).path("orderNo").asText());
        aOrderNos.add(pageA2.path("list").get(0).path("orderNo").asText());
        assertEquals(Set.of(orderA1, orderA2), aOrderNos);
        assertFalse(aOrderNos.contains(orderB));

        JsonNode pageB = assertSuccess(getJson("/api/orders/page", tokenB()));
        assertEquals(1, pageB.path("total").asLong());
        assertEquals(1, pageB.path("page").asInt());
        assertEquals(10, pageB.path("size").asInt());
        assertEquals(BUYER_B_ID, pageB.path("list").get(0).path("buyerId").asLong());
        assertEquals(orderB, pageB.path("list").get(0).path("orderNo").asText());

        JsonNode created = assertSuccess(getJson("/api/orders/page?status=CREATED", tokenA()));
        assertEquals(2, created.path("total").asLong());
        JsonNode paid = assertSuccess(getJson("/api/orders/page?status=PAID", tokenA()));
        assertEquals(0, paid.path("total").asLong());
        assertEquals(0, paid.path("list").size());
        assertEquals(1, paid.path("page").asInt());
        assertEquals(10, paid.path("size").asInt());

        // 空串 status 按“不过滤”处理；空白串是非法状态值，返回 400。
        JsonNode emptyStatus = assertSuccess(getJson("/api/orders/page?status=", tokenA()));
        assertEquals(2, emptyStatus.path("total").asLong());
        MvcResult blankStatus = mockMvc.perform(MockMvcRequestBuilders.get("/api/orders/page")
                .param("status", " ")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA())).andReturn();
        assertError(blankStatus, 400, ErrorCode.PARAM_ERROR.getCode(), null);

        // 合法的最大分页大小可以通过。
        JsonNode maxSize = assertSuccess(getJson("/api/orders/page?page=1&size=100", tokenA()));
        assertEquals(2, maxSize.path("total").asLong());
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "page=0", "page=-1", "size=0", "size=101",
            "page=abc", "size=abc", "page=", "size=",
            "status=UNKNOWN", "status=created"
    })
    void invalidPageParametersReturn400BeforeCallingUserAbility(String query) throws Exception {
        MvcResult result = getJson("/api/orders/page?" + query, tokenA());

        JsonNode body = assertError(result, 400, ErrorCode.PARAM_ERROR.getCode(), null);
        assertFalse(body.path("message").asText().isBlank(), "400 必须带可读的 message");
        verify(userAbility, never()).currentBuyer();
        assertRowCount("orders", 0);
    }

    @Test
    void paymentFlowIsIdempotentAndUpdatesBothStatesOnce() throws Exception {
        String orderNo = createDefaultOrder(tokenA());

        JsonNode firstPayment = assertSuccess(postJson("/api/payments", tokenA(),
                paymentBody(orderNo, "ALIPAY")));
        String paymentNo = firstPayment.path("paymentNo").asText();
        assertTrue(paymentNo.matches("PAY[0-9a-f]{32}"), "支付单号应为 PAY + 32 位小写十六进制 UUID");
        assertEquals(orderNo, firstPayment.path("orderNo").asText());
        assertEquals(1900L, firstPayment.path("amount").asLong());
        assertEquals("INIT", firstPayment.path("status").asText());
        assertFalse(firstPayment.has("channel"), "channel 不落库也不应出现在响应中");

        // 同一订单重复创建支付单：复用 INIT，不新增记录、不改变单号。
        JsonNode reused = assertSuccess(postJson("/api/payments", tokenA(),
                paymentBody(orderNo, "WECHAT")));
        assertEquals(paymentNo, reused.path("paymentNo").asText());
        assertEquals("INIT", reused.path("status").asText());
        assertRowCount("payment", 1);

        JsonNode paid = assertSuccess(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()));
        assertEquals(paymentNo, paid.path("paymentNo").asText());
        assertEquals(orderNo, paid.path("orderNo").asText());
        assertEquals(1900L, paid.path("amount").asLong());
        assertEquals("SUCCESS", paid.path("status").asText());
        assertPaymentState(paymentNo, "SUCCESS", 1);
        assertOrderState(orderNo, "PAID", 1);

        // 已 SUCCESS 的支付单再次 mock-success 必须幂等返回，不产生第二次更新。
        JsonNode paidAgain = assertSuccess(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()));
        assertEquals("SUCCESS", paidAgain.path("status").asText());
        assertPaymentState(paymentNo, "SUCCESS", 1);
        assertOrderState(orderNo, "PAID", 1);

        JsonNode paymentDetail = assertSuccess(getJson("/api/payments/" + paymentNo, tokenA()));
        assertEquals("SUCCESS", paymentDetail.path("status").asText());
        assertEquals(paymentNo, paymentDetail.path("paymentNo").asText());
        JsonNode orderDetail = assertSuccess(getJson("/api/orders/" + orderNo, tokenA()));
        assertEquals("PAID", orderDetail.path("status").asText());
        assertEquals(2, orderDetail.path("items").size());
        assertEquals(500L, orderDetail.path("items").get(0).path("price").asLong());

        // 订单已 PAID，再发起支付返回 409/5104。
        assertError(postJson("/api/payments", tokenA(), paymentBody(orderNo, "ALIPAY")),
                409, ErrorCode.INVALID_STATUS.getCode(), "当前订单状态不允许发起支付");
        assertRowCount("payment", 1);
    }

    @Test
    void rejectsCrossBuyerAccessWithoutChangingState() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);

        assertError(getJson("/api/orders/" + orderNo, tokenB()),
                403, ErrorCode.FORBIDDEN.getCode(), "无权访问该订单");
        assertError(getJson("/api/payments/" + paymentNo, tokenB()),
                403, ErrorCode.FORBIDDEN.getCode(), null);
        assertError(postJson("/api/payments", tokenB(), paymentBody(orderNo, "ALIPAY")),
                403, ErrorCode.FORBIDDEN.getCode(), null);
        assertError(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenB()),
                403, ErrorCode.FORBIDDEN.getCode(), null);
        JsonNode pageB = assertSuccess(getJson("/api/orders/page", tokenB()));
        assertEquals(0, pageB.path("total").asLong());
        assertEquals(0, pageB.path("list").size());

        assertRowCount("orders", 1);
        assertRowCount("payment", 1);
        assertOrderState(orderNo, "CREATED", 0);
        assertPaymentState(paymentNo, "INIT", 0);
    }

    @Test
    void missingOrInvalidTokenReturns401AndPreflightIsNotBlocked() throws Exception {
        // 未携带 token 的 GET/POST 都应被拦截器拦截，不能触发用户或商品能力。
        MvcResult missingGet = mockMvc.perform(MockMvcRequestBuilders.get("/api/orders/page")).andReturn();
        assertError(missingGet, 401, ErrorCode.UNAUTHORIZED.getCode(), "缺少 token");

        MvcResult wrongScheme = mockMvc.perform(MockMvcRequestBuilders.get("/api/orders/page")
                .header(HttpHeaders.AUTHORIZATION, "Basic abc")).andReturn();
        assertError(wrongScheme, 401, ErrorCode.UNAUTHORIZED.getCode(), "缺少 token");

        MvcResult invalidToken = mockMvc.perform(MockMvcRequestBuilders.get("/api/orders/page")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value")).andReturn();
        assertError(invalidToken, 401, ErrorCode.UNAUTHORIZED.getCode(), "token 无效或已过期");

        MvcResult missingPost = mockMvc.perform(MockMvcRequestBuilders.post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentBody("ORD-not-exist", "ALIPAY"))).andReturn();
        assertError(missingPost, 401, ErrorCode.UNAUTHORIZED.getCode(), "缺少 token");

        verifyNoInteractions(userAbility, productAbility);
        assertRowCount("orders", 0);
        assertRowCount("payment", 0);

        // CORS 预检不携带 Authorization，拦截器必须放行；OPTIONS 不应进入业务方法。
        MvcResult preflight = mockMvc.perform(MockMvcRequestBuilders.options("/api/orders")).andReturn();
        assertEquals(200, preflight.getResponse().getStatus());
        verify(userAbility, never()).currentBuyer();
    }

    static Stream<String> invalidOrderBodies() {
        return Stream.of(
                "{}",
                "{\"items\":[]}",
                "{\"items\":null}",
                "{\"items\":[null]}",
                "{\"items\":[{}]}",
                "{\"items\":[{\"skuId\":null,\"quantity\":1}]}",
                "{\"items\":[{\"quantity\":1}]}",
                "{\"items\":[{\"skuId\":10}]}",
                "{\"items\":[{\"skuId\":10,\"quantity\":0}]}",
                "{\"items\":[{\"skuId\":10,\"quantity\":-1}]}",
                "{\"items\":[{\"skuId\":-1,\"quantity\":1}]}",
                "{\"items\":[{\"skuId\":10,\"quantity\":2147483648}]}",
                "{\"items\":[{\"skuId\":10,\"quantity\":\"abc\"}]}",
                "{\"items\":[{\"skuId\":\"abc\",\"quantity\":1}]}",
                "{\"items\":[",
                ""
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidOrderBodies")
    void invalidCreateOrderBodiesReturn400BeforeCallingAnyAbility(String body) throws Exception {
        MvcResult result = postJson("/api/orders", tokenA(), body);

        JsonNode response = assertError(result, 400, ErrorCode.PARAM_ERROR.getCode(), null);
        assertFalse(response.path("message").asText().isBlank(), "400 必须带可读的 message");
        verify(userAbility, never()).currentBuyer();
        verifyNoInteractions(productAbility);
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);
    }

    @Test
    void duplicateSkuAndInvalidBusinessPriceAreRejectedBeforeStockDeduction() throws Exception {
        MvcResult duplicate = postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":1},{"skuId":10,"quantity":2}]}
                """);
        assertError(duplicate, 400, ErrorCode.PARAM_ERROR.getCode(), null);
        verify(productAbility, never()).deductStock(anyLong(), anyInt());
        assertRowCount("orders", 0);

        // 商品域返回负价格，领域层必须拒绝，不能生成负金额订单或扣库存。
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, -1L));
        MvcResult negativePrice = postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":1}]}
                """);
        assertError(negativePrice, 400, ErrorCode.PARAM_ERROR.getCode(), null);
        verify(productAbility, never()).deductStock(anyLong(), anyInt());
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "{}",
            "{\"orderNo\":null}",
            "{\"orderNo\":\"   \"}",
            "{\"orderNo\":[]}",
            "{\"orderNo\":",
            ""
    })
    void invalidCreatePaymentBodiesReturn400BeforeCallingUserAbility(String body) throws Exception {
        MvcResult result = postJson("/api/payments", tokenA(), body);

        JsonNode response = assertError(result, 400, ErrorCode.PARAM_ERROR.getCode(), null);
        assertFalse(response.path("message").asText().isBlank(), "400 必须带可读的 message");
        verify(userAbility, never()).currentBuyer();
        verifyNoInteractions(productAbility);
        assertRowCount("payment", 0);
    }

    @Test
    void disabledBuyerAndDependencyFailuresMapTo403And503() throws Exception {
        assertError(postJson("/api/orders", token(tokenService, DISABLED_BUYER_ACCOUNT_ID),
                        orderBody(10L, 1)),
                403, ErrorCode.FORBIDDEN.getCode(), "当前买家不存在或未启用");
        verifyNoInteractions(productAbility);
        assertRowCount("orders", 0);

        // 用户域依赖不可用：503，不能继续查 SKU 或扣库存。
        assertError(getJson("/api/orders/page", token(tokenService, DEPENDENCY_FAILURE_ACCOUNT_ID)),
                503, ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), null);
        verifyNoInteractions(productAbility);

        // 商品域依赖不可用：503，不能写本地订单。
        when(productAbility.getSku(12L)).thenThrow(
                new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE, "商品域不可用"));
        assertError(postJson("/api/orders", tokenA(), orderBody(12L, 1)),
                503, ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), "商品域不可用");
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);
    }

    @Test
    void unavailableSkuAndStockShortageReturn400Or409WithoutOrderRows(CapturedOutput output) throws Exception {
        when(productAbility.getSku(99L)).thenThrow(
                new BizException(ErrorCode.PARAM_ERROR, "SKU 不存在或不可售"));
        assertError(postJson("/api/orders", tokenA(), orderBody(99L, 1)),
                400, ErrorCode.PARAM_ERROR.getCode(), "SKU 不存在或不可售");
        verify(productAbility, never()).deductStock(anyLong(), anyInt());

        when(productAbility.deductStock(10L, 2)).thenThrow(
                new BizException(ErrorCode.STOCK_NOT_ENOUGH));
        assertError(postJson("/api/orders", tokenA(), orderBody(10L, 2)),
                409, ErrorCode.STOCK_NOT_ENOUGH.getCode(), null);
        assertTrue(output.getAll().contains("下单扣减库存失败，已扣库存不回补"),
                "扣库存失败必须记录明确 ERROR 日志");
        verify(productAbility).deductStock(10L, 2);
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);

        // 多明细场景：第一项已扣成功、第二项库存不足时，本地单据不能留下。
        when(productAbility.deductStock(11L, 3)).thenThrow(
                new BizException(ErrorCode.STOCK_NOT_ENOUGH));
        MvcResult secondItemFails = postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":1},{"skuId":11,"quantity":3}]}
                """);
        assertError(secondItemFails, 409, ErrorCode.STOCK_NOT_ENOUGH.getCode(), null);
        verify(productAbility).deductStock(10L, 1);
        verify(productAbility).deductStock(11L, 3);
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);
        // ProductAbility 接口只有 deductStock，不存在回补/取消扣减方法；这里只验证本地回滚与告警。
    }

    @Test
    void orderSaveFailureLogsD08BErrorAndLeavesNoLocalRows(CapturedOutput output) throws Exception {
        controllableOrderDomainFacade.rejectNextSave();

        assertError(postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":2},{"skuId":11,"quantity":3}]}
                """), 500, ErrorCode.INTERNAL_ERROR.getCode(), "系统异常");

        verify(productAbility).deductStock(10L, 2);
        verify(productAbility).deductStock(11L, 3);
        assertTrue(output.getAll().contains("下单落库失败，已扣库存不回补"),
                "落库失败必须记录 ERROR 告警，且明确说明已扣库存不回补");
        assertRowCount("orders", 0);
        assertRowCount("order_item", 0);
        // D08-B 没有自动补偿：ProductAbility 只暴露 deductStock，没有回补接口，扣减调用只发生一次。

        // 关闭故障注入后可以正常下单，说明失败没有污染后续请求。
        controllableOrderDomainFacade.allowSave();
        JsonNode retried = assertSuccess(postJson("/api/orders", tokenA(), """
                {"items":[{"skuId":10,"quantity":2},{"skuId":11,"quantity":3}]}
                """));
        assertTrue(retried.path("orderNo").asText().startsWith("ORD"));
        assertRowCount("orders", 1);
        assertRowCount("order_item", 2);
    }

    @Test
    void missingResourcesReturn404AndCorruptedPaymentRelationReturns500WithoutLeakingState() throws Exception {
        assertError(getJson("/api/orders/ORD-does-not-exist", tokenA()),
                404, ErrorCode.ORDER_NOT_FOUND.getCode(), "订单不存在");
        assertError(postJson("/api/payments", tokenA(), paymentBody("ORD-does-not-exist", "ALIPAY")),
                404, ErrorCode.ORDER_NOT_FOUND.getCode(), "订单不存在");
        assertError(getJson("/api/payments/PAY-does-not-exist", tokenA()),
                404, ErrorCode.PAYMENT_NOT_FOUND.getCode(), "支付单不存在");
        assertError(postNoBody("/api/payments/PAY-does-not-exist/mock-success", tokenA()),
                404, ErrorCode.PAYMENT_NOT_FOUND.getCode(), "支付单不存在");
        assertRowCount("payment", 0);

        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);

        // 仅测试中构造“支付单还在、所属订单丢了”的损坏数据关系。
        jdbc.update("DELETE FROM order_item WHERE order_no=?", orderNo);
        jdbc.update("DELETE FROM orders WHERE order_no=?", orderNo);

        MvcResult detail = getJson("/api/payments/" + paymentNo, tokenA());
        assertError(detail, 500, ErrorCode.INTERNAL_ERROR.getCode(), "系统异常");
        String rawDetail = detail.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertFalse(rawDetail.contains("INIT"), "500 响应不能泄露支付单状态");
        assertFalse(rawDetail.contains("SUCCESS"), "500 响应不能泄露支付单状态");

        // mock-success 同样不能更新支付单或暴露状态，返回 500 且支付单保持 INIT。
        assertError(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()),
                500, ErrorCode.INTERNAL_ERROR.getCode(), "系统异常");
        assertPaymentState(paymentNo, "INIT", 0);
    }

    @Test
    void failedPaymentRejectsRecreationAndMockSuccess() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);
        // 模拟异步支付渠道将支付单置为 FAILED；订单仍为 CREATED。
        jdbc.update("UPDATE payment SET status='FAILED', version=version+1 WHERE payment_no=?", paymentNo);

        assertError(postJson("/api/payments", tokenA(), paymentBody(orderNo, "ALIPAY")),
                409, ErrorCode.DUPLICATE_PAY.getCode(), "重复支付");
        assertError(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()),
                409, ErrorCode.INVALID_STATUS.getCode(), null);
        assertPaymentState(paymentNo, "FAILED", 1);
        assertOrderState(orderNo, "CREATED", 0);
        assertRowCount("payment", 1);
    }

    @Test
    void initPaymentCannotMockSuccessWhenOrderIsNoLongerCreated() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);
        jdbc.update("UPDATE orders SET status='PAID', version=version+1 WHERE order_no=?", orderNo);

        assertError(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()),
                409, ErrorCode.INVALID_STATUS.getCode(), "当前订单状态不允许标记为已支付");
        assertPaymentState(paymentNo, "INIT", 0);
        assertOrderState(orderNo, "PAID", 1);
    }

    @Test
    void mockSuccessRollsBackPaymentWhenOrderConditionalUpdateMissesThenRetrySucceeds() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);

        // 模拟支付单条件更新成功、但订单条件更新影响 0 行：整笔本地事务必须回滚。
        controllableOrderDomainFacade.rejectNextMarkPaid();
        assertError(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()),
                409, ErrorCode.INVALID_STATUS.getCode(), "订单状态已变化，无法标记为已支付");
        assertPaymentState(paymentNo, "INIT", 0);
        assertOrderState(orderNo, "CREATED", 0);

        controllableOrderDomainFacade.allowMarkPaid();
        JsonNode retried = assertSuccess(postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()));
        assertEquals("SUCCESS", retried.path("status").asText());
        assertPaymentState(paymentNo, "SUCCESS", 1);
        assertOrderState(orderNo, "PAID", 1);
    }

    @Test
    void concurrentHttpCreatePaymentReturnsOneInitPayment() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        int threads = 10;

        List<MvcResult> results = concurrently(threads,
                () -> postJson("/api/payments", tokenA(), paymentBody(orderNo, "ALIPAY")));

        Set<String> paymentNos = new HashSet<>();
        for (MvcResult result : results) {
            JsonNode data = assertSuccess(result);
            assertEquals("INIT", data.path("status").asText());
            assertEquals(orderNo, data.path("orderNo").asText());
            paymentNos.add(data.path("paymentNo").asText());
        }
        assertEquals(1, paymentNos.size(), "并发创建同一订单的支付单必须只返回一个支付单号");
        assertRowCount("payment", 1);
        String paymentNo = paymentNos.iterator().next();
        assertPaymentState(paymentNo, "INIT", 0);
        assertOrderState(orderNo, "CREATED", 0);
    }

    @Test
    void concurrentHttpMockSuccessReturnsSuccessAndUpdatesBothRowsOnce() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        String paymentNo = createPayment(tokenA(), orderNo);
        int threads = 10;

        List<MvcResult> results = concurrently(threads,
                () -> postNoBody("/api/payments/" + paymentNo + "/mock-success", tokenA()));

        for (MvcResult result : results) {
            JsonNode data = assertSuccess(result);
            assertEquals("SUCCESS", data.path("status").asText());
            assertEquals(paymentNo, data.path("paymentNo").asText());
            assertEquals(orderNo, data.path("orderNo").asText());
        }
        assertRowCount("payment", 1);
        assertPaymentState(paymentNo, "SUCCESS", 1);
        assertOrderState(orderNo, "PAID", 1);
    }

    /**
     * 选修的取消接口没有开放：未开放路径应为 404、已知路径的不支持方法应为 405，
     * 两者都是路由层标准响应，不应被兜底成 500 或套用业务 ApiResponse。
     * 取消请求也不能改动订单，避免“接口虽报错但副作用已经发生”。
     */
    @Test
    void unexposedCancelAndUnsupportedRoutesDoNotBecomeServerErrors() throws Exception {
        String orderNo = createDefaultOrder(tokenA());
        int ordersBefore = countRows("orders");

        MvcResult cancel = postNoBody("/api/orders/" + orderNo + "/cancel", tokenA());
        int cancelStatus = cancel.getResponse().getStatus();
        assertEquals(404, cancelStatus,
                () -> "取消接口未开放，路径应返回 404，实际 HTTP " + cancelStatus
                        + "，body=" + safeBody(cancel));
        assertTrue(cancel.getResponse().getContentAsByteArray().length == 0,
                () -> "未开放路由的 404 必须为空体，不能返回 Spring 默认错误 JSON 或业务 ApiResponse，实际 body="
                        + safeBody(cancel));
        assertFalse(cancel.getResponse().containsHeader(HttpHeaders.ALLOW),
                "404（路径不存在）不应携带仅用于 405 的 Allow 头");
        assertEquals("CREATED", jdbc.queryForObject(
                "SELECT status FROM orders WHERE order_no=?", String.class, orderNo),
                "取消接口未开放，订单状态不能被改变");
        assertEquals(0, jdbc.queryForObject(
                "SELECT version FROM orders WHERE order_no=?", Integer.class, orderNo),
                "取消接口未开放，不应更新订单");
        assertEquals(ordersBefore, countRows("orders"));

        MvcResult wrongMethod = getJson("/api/orders", tokenA());
        assertEquals(405, wrongMethod.getResponse().getStatus(),
                () -> "对只支持 POST 的 /api/orders 发 GET 应返回 405，实际 body=" + safeBody(wrongMethod));
        assertTrue(wrongMethod.getResponse().getContentAsByteArray().length == 0,
                () -> "405 路由层错误必须为空体，不能返回 Spring 默认错误 JSON 或业务 ApiResponse，实际 body="
                        + safeBody(wrongMethod));
        assertTrue(Optional.ofNullable(wrongMethod.getResponse().getHeader(HttpHeaders.ALLOW))
                        .map(value -> value.contains("POST")).orElse(false),
                "405 响应应保留 Allow 头并指明 POST");

        MvcResult unknownPath = getJson("/api/unknown-path", tokenA());
        assertEquals(404, unknownPath.getResponse().getStatus(),
                () -> "未知 API 路径应返回 404，实际 body=" + safeBody(unknownPath));
        assertTrue(unknownPath.getResponse().getContentAsByteArray().length == 0,
                () -> "未知路径的 404 必须为空体，不能返回 Spring 默认错误 JSON 或业务 ApiResponse，实际 body="
                        + safeBody(unknownPath));
    }

    @Test
    void openApiDocsExposeSixEndpointsChineseMetadataAndBearerScheme() throws Exception {
        MvcResult docsResult = mockMvc.perform(MockMvcRequestBuilders.get("/v3/api-docs")).andReturn();
        assertEquals(200, docsResult.getResponse().getStatus());
        JsonNode docs = objectMapper.readTree(
                docsResult.getResponse().getContentAsString(StandardCharsets.UTF_8));

        assertTrue(docs.path("openapi").asText().startsWith("3."));
        assertEquals("pay-service · 支付域 API", docs.path("info").path("title").asText());
        assertEquals("1.0.0", docs.path("info").path("version").asText());
        assertTrue(docs.path("info").path("description").asText().contains("Bearer"));

        JsonNode schemes = docs.path("components").path("securitySchemes");
        JsonNode bearer = schemes.path("bearerAuth");
        assertEquals("http", bearer.path("type").asText());
        assertEquals("bearer", bearer.path("scheme").asText());
        assertEquals("JWT", bearer.path("bearerFormat").asText());
        assertTrue(docs.path("security").isArray() && docs.path("security").size() > 0);
        assertTrue(docs.path("security").get(0).has("bearerAuth"));

        JsonNode paths = docs.path("paths");
        assertTrue(paths.path("/api/orders").has("post"));
        assertTrue(paths.path("/api/orders/{orderNo}").has("get"));
        assertTrue(paths.path("/api/orders/page").has("get"));
        assertTrue(paths.path("/api/payments").has("post"));
        assertTrue(paths.path("/api/payments/{paymentNo}").has("get"));
        assertTrue(paths.path("/api/payments/{paymentNo}/mock-success").has("post"));
        assertFalse(paths.has("/api/orders/cancel"), "取消订单是选修功能，本轮不能暴露");
        paths.fieldNames().forEachRemaining(path ->
                assertFalse(path.toLowerCase().contains("cancel"), "不能暴露取消订单接口：" + path));

        String paymentPostSummary = paths.path("/api/payments").path("post").path("summary").asText();
        String orderPostSummary = paths.path("/api/orders").path("post").path("summary").asText();
        assertFalse(orderPostSummary.isBlank());
        assertFalse(paymentPostSummary.isBlank());

        MvcResult swaggerUi = mockMvc.perform(
                MockMvcRequestBuilders.get("/swagger-ui/index.html")).andReturn();
        assertEquals(200, swaggerUi.getResponse().getStatus());
    }

    // ------------------------------ 请求/断言辅助 ------------------------------

    private BuyerInfo currentBuyerFromUserContext() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || loginUser.getAccountId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        long accountId = loginUser.getAccountId();
        if (accountId == BUYER_A_ACCOUNT_ID) {
            return buyer(BUYER_A_ID, accountId, "买家A", 1);
        }
        if (accountId == BUYER_B_ACCOUNT_ID) {
            return buyer(BUYER_B_ID, accountId, "买家B", 1);
        }
        if (accountId == DISABLED_BUYER_ACCOUNT_ID) {
            return buyer(300L, accountId, "禁用买家", 0);
        }
        if (accountId == DEPENDENCY_FAILURE_ACCOUNT_ID) {
            throw new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE, "用户域暂时不可用");
        }
        throw new BizException(ErrorCode.FORBIDDEN);
    }

    private BuyerInfo buyer(long buyerId, long accountId, String name, int status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setAccountId(accountId);
        buyer.setName(name);
        buyer.setStatus(status);
        return buyer;
    }

    private SkuInfo sku(long skuId, long productId, long price) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(skuId);
        sku.setProductId(productId);
        sku.setPrice(price);
        sku.setStock(99);
        sku.setStatus(1);
        sku.setProductStatus("ON");
        sku.setSellable(Boolean.TRUE);
        return sku;
    }

    private ProductInfo product(long productId, String name) {
        ProductInfo product = new ProductInfo();
        product.setProductId(productId);
        product.setName(name);
        return product;
    }

    private String tokenA() {
        return token(tokenService, BUYER_A_ACCOUNT_ID);
    }

    private String tokenB() {
        return token(tokenService, BUYER_B_ACCOUNT_ID);
    }

    private String token(TokenService service, long accountId) {
        return service.issue(new LoginUser(accountId, accountId + 1000L, "BUYER", "测试买家" + accountId));
    }

    private String orderBody(long skuId, int quantity) {
        return "{\"items\":[{\"skuId\":" + skuId + ",\"quantity\":" + quantity + "}]}";
    }

    private String paymentBody(String orderNo, String channel) {
        return "{\"orderNo\":\"" + orderNo + "\",\"channel\":\"" + channel + "\"}";
    }

    private String createDefaultOrder(String token) throws Exception {
        JsonNode order = assertSuccess(postJson("/api/orders", token, """
                {"items":[{"skuId":10,"quantity":2},{"skuId":11,"quantity":3}]}
                """));
        return order.path("orderNo").asText();
    }

    private String createPayment(String token, String orderNo) throws Exception {
        JsonNode payment = assertSuccess(postJson("/api/payments", token, paymentBody(orderNo, "ALIPAY")));
        return payment.path("paymentNo").asText();
    }

    private MvcResult postJson(String path, String token, String body) throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
        return mockMvc.perform(withToken(request, token)).andReturn();
    }

    private MvcResult postNoBody(String path, String token) throws Exception {
        return mockMvc.perform(withToken(MockMvcRequestBuilders.post(path), token)).andReturn();
    }

    private MvcResult getJson(String path, String token) throws Exception {
        return mockMvc.perform(withToken(MockMvcRequestBuilders.get(path), token)).andReturn();
    }

    private MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private JsonNode responseJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode assertSuccess(MvcResult result) throws Exception {
        assertEquals(200, result.getResponse().getStatus(),
                () -> "期望 HTTP 200，实际 body=" + safeBody(result));
        JsonNode body = responseJson(result);
        assertEquals(0, body.path("code").asInt(), () -> "期望业务码 0，实际 body=" + safeBody(result));
        assertEquals("success", body.path("message").asText());
        assertFalse(body.path("data").isNull() || body.path("data").isMissingNode(),
                "成功响应必须包含 data");
        return body.path("data");
    }

    private JsonNode assertError(MvcResult result, int httpStatus, int code, String expectedMessage) throws Exception {
        assertEquals(httpStatus, result.getResponse().getStatus(),
                () -> "期望 HTTP " + httpStatus + "，实际 body=" + safeBody(result));
        JsonNode body = responseJson(result);
        assertEquals(code, body.path("code").asInt(), () -> "期望业务码 " + code + "，实际 body=" + safeBody(result));
        assertTrue(body.path("data").isNull() || body.path("data").isMissingNode(),
                "错误响应 data 必须为 null，不能携带有状态的数据");
        assertFalse(body.path("message").asText().isBlank(), "错误响应必须带可读的 message");
        if (expectedMessage != null) {
            assertEquals(expectedMessage, body.path("message").asText());
        }
        return body;
    }

    private String safeBody(MvcResult result) {
        try {
            String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            return body.length() > 500 ? body.substring(0, 500) + "..." : body;
        } catch (Exception exception) {
            return "<无法读取响应体: " + exception.getMessage() + ">";
        }
    }

    private int countRows(String table) {
        // 表名只来自本测试文件中的固定字面量，不接收外部输入。
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private void assertRowCount(String table, int expected) {
        assertEquals(expected, countRows(table), "表 " + table + " 行数不符合预期");
    }

    private void assertOrderState(String orderNo, String expectedStatus, int expectedVersion) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, version FROM orders WHERE order_no=?", orderNo);
        assertEquals(expectedStatus, row.get("status"));
        assertEquals(expectedVersion, ((Number) row.get("version")).intValue());
    }

    private void assertPaymentState(String paymentNo, String expectedStatus, int expectedVersion) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, version FROM payment WHERE payment_no=?", paymentNo);
        assertEquals(expectedStatus, row.get("status"));
        assertEquals(expectedVersion, ((Number) row.get("version")).intValue());
    }

    /**
     * 用固定线程池和 ready/start 双 latch 让所有 HTTP 请求尽量同时发出。
     * 任一工作线程异常都通过 Future.get 抛回主线程，避免并发断言被静默吞掉。
     */
    private <T> List<T> concurrently(int threadCount, Callable<T> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>(threadCount);
        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("并发测试等待统一开始超时");
                    }
                    return task.call();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发测试工作线程未就绪");
            start.countDown();
            List<T> results = new ArrayList<>(threadCount);
            for (Future<T> future : futures) {
                try {
                    results.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof Exception actual) {
                        throw actual;
                    }
                    throw new AssertionError("并发工作线程失败", cause);
                }
            }
            return results;
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    /** 仅测试上下文注册：用 @Primary 包装门面注入到用例中，用于模拟落库失败和条件更新未命中。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class RejectingOrderDomainFacadeConfiguration {
        @Bean
        @Primary
        RejectingOrderDomainFacade rejectingOrderDomainFacade(OrderDomainFacadeImpl delegate) {
            return new RejectingOrderDomainFacade(delegate);
        }
    }

    /** 其余调用原样委托生产门面，只暴露 save / markPaidIfCreated 两个故障注入开关。 */
    static class RejectingOrderDomainFacade implements OrderDomainFacade {
        private final OrderDomainFacade delegate;
        private volatile boolean rejectSave;
        private volatile boolean rejectMarkPaid;

        RejectingOrderDomainFacade(OrderDomainFacade delegate) {
            this.delegate = delegate;
        }

        void rejectNextSave() {
            this.rejectSave = true;
        }

        void allowSave() {
            this.rejectSave = false;
        }

        void rejectNextMarkPaid() {
            this.rejectMarkPaid = true;
        }

        void allowMarkPaid() {
            this.rejectMarkPaid = false;
        }

        @Override
        public Order save(Order order) {
            if (rejectSave) {
                throw new IllegalStateException("测试注入：模拟下单落库失败");
            }
            return delegate.save(order);
        }

        @Override
        public Order getByOrderNo(String orderNo) {
            return delegate.getByOrderNo(orderNo);
        }

        @Override
        public Optional<Order> findByOrderNo(String orderNo) {
            return delegate.findByOrderNo(orderNo);
        }

        @Override
        public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
            return delegate.page(buyerId, page, size, status);
        }

        @Override
        public boolean markPaidIfCreated(String orderNo) {
            return !rejectMarkPaid && delegate.markPaidIfCreated(orderNo);
        }
    }
}
