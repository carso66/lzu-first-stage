package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxyConstants;
import com.xingyun.training.pay.infrastructure.port.rpc.product.StockDeductPayload;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 商品域响应防腐测试：覆盖三个能力、严格协议、失败映射、参数前置校验与资源关闭。 */
class ProductAbilityImplTest {

    private static final String SKU_DATA =
            "{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                    + "\"status\":1,\"productStatus\":\"DRAFT\",\"sellable\":false}";
    private static final String PRODUCT_DATA = "{\"id\":20,\"name\":\"测试商品\",\"status\":\"ON\",\"skus\":[]}";

    private final ProductProxy proxy = mock(ProductProxy.class);
    private final ProductAbilityImpl ability = new ProductAbilityImpl(proxy);

    /** SKU 编号、价格和库存分别映射，允许零价格/零库存/不可售快照。 */
    @Test
    void mapsEverySkuField() {
        when(proxy.getSku(10L)).thenReturn(response(200, success(SKU_DATA)));

        SkuInfo sku = ability.getSku(10L);

        assertEquals(10L, sku.getSkuId());
        assertEquals(20L, sku.getProductId());
        assertEquals("红色", sku.getSpec());
        assertEquals(0L, sku.getPrice());
        assertEquals(0, sku.getStock());
        assertEquals(1, sku.getStatus());
        assertEquals("DRAFT", sku.getProductStatus());
        assertFalse(sku.getSellable());
        assertEquals(AbilityConstants.FEIGN, ability.provider());
        verify(proxy).getSku(10L);
    }

    /** 商品名只取 name，完整 skus 等未消费字段不进入支付模型。 */
    @Test
    void mapsOnlyProductIdentityAndName() {
        when(proxy.getProduct(20L)).thenReturn(response(200, success(PRODUCT_DATA)));

        ProductInfo product = ability.getProduct(20L);

        assertEquals(20L, product.getProductId());
        assertEquals("测试商品", product.getName());
        verify(proxy).getProduct(20L);
    }

    /** 扣库存携带独立请求体且仅 data=true 算成功；有副作用调用只发生一次。 */
    @Test
    void deductsStockOnlyOnExplicitTrue() {
        when(proxy.deductStock(10L, new StockDeductPayload(2))).thenReturn(response(200,
                "{\"code\":0,\"message\":\"success\",\"data\":true}"));

        assertTrue(ability.deductStock(10L, 2));

        verify(proxy).deductStock(10L, new StockDeductPayload(2));
    }

    /** 非法编号/数量必须本地拒绝，不向商品域发送无效请求。 */
    @Test
    void rejectsInvalidArgumentsBeforeCallingUpstream() {
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getSku(null));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getSku(0L));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getSku(-1L));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getProduct(null));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getProduct(0L));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.getProduct(-1L));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.deductStock(1L, 0));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.deductStock(1L, -1));
        assertError(ErrorCode.PARAM_ERROR, () -> ability.deductStock(0L, 1));

        verifyNoInteractions(proxy);
    }

    /** 401 保留认证语义；SKU 403/404 与 4201 是参数错误，其余失败是依赖故障。 */
    @ParameterizedTest
    @CsvSource({
            "401,401,401", "403,403,400", "403,4201,400", "404,404,400", "404,4201,400",
            "400,400,503", "409,4202,503", "429,429,503", "500,500,503", "503,503,503",
            // 非 200 且未认可的状态不按业务码兜底。
            "400,4201,503", "409,4201,503", "429,403,503", "500,4201,503"
    })
    void mapsSkuFailures(int status, int code, int expectedCode) {
        when(proxy.getSku(10L)).thenReturn(response(status, errorBody(code)));

        assertErrorCode(expectedCode, () -> ability.getSku(10L));
    }

    /** 商品名能力只把 404/4101 映射为参数错误，其他失败不能伪装成商品不存在。 */
    @ParameterizedTest
    @CsvSource({
            "401,401,401", "404,404,400", "404,4101,400",
            "403,403,503", "400,400,503", "409,409,503", "500,500,503", "503,503,503",
            // 403/409/500 不是商品名能力认可的失败状态，不能把其中的 4101/404 猜成参数错误。
            "403,4101,503", "409,404,503", "500,4101,503"
    })
    void mapsProductFailures(int status, int code, int expectedCode) {
        when(proxy.getProduct(20L)).thenReturn(response(status, errorBody(code)));

        assertErrorCode(expectedCode, () -> ability.getProduct(20L));
    }

    /** 扣库存失败映射：认可的403/404对应参数错误，409对应库存不足；其余状态一律依赖故障。 */
    @ParameterizedTest
    @CsvSource({
            "401,401,401", "403,403,400", "404,404,400", "404,4201,400",
            "409,409,5102", "409,4202,5102", "400,400,503",
            "500,500,503", "503,503,503",
            // 400/429/500 不是扣库存认可的失败状态，业务码 4202 也不能映射为库存不足。
            "400,4202,503", "429,4202,503", "500,4201,503", "500,4202,503"
    })
    void mapsDeductFailures(int status, int code, int expectedCode) {
        when(proxy.deductStock(10L, new StockDeductPayload(2))).thenReturn(response(status, errorBody(code)));

        assertErrorCode(expectedCode, () -> ability.deductStock(10L, 2));
    }

    /** HTTP 200 携带非零业务码时按业务码映射，状态与业务码冲突时按依赖故障拒绝。 */
    @Test
    void mapsBusinessCodesAndDetectsConflicts() {
        when(proxy.getSku(10L)).thenReturn(response(200, errorBody(4201)));
        assertErrorCode(ErrorCode.PARAM_ERROR.getCode(), () -> ability.getSku(10L));

        when(proxy.getProduct(20L)).thenReturn(response(200, errorBody(4101)));
        assertErrorCode(ErrorCode.PARAM_ERROR.getCode(), () -> ability.getProduct(20L));

        when(proxy.deductStock(10L, new StockDeductPayload(2))).thenReturn(response(200, errorBody(4202)));
        assertErrorCode(ErrorCode.STOCK_NOT_ENOUGH.getCode(), () -> ability.deductStock(10L, 2));

        // 409 表示库存冲突，4201 表示 SKU 不存在，互相对立，不能猜测采用哪一个。
        when(proxy.deductStock(10L, new StockDeductPayload(2))).thenReturn(response(409, errorBody(4201)));
        assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.deductStock(10L, 2));
    }

    /** 200 成功正文必须严格满足 SKU 契约，任何缺失、类型错误或范围错误都拒绝。 */
    @Test
    void rejectsInvalidSkuSuccessPayloads() {
        List<String> invalid = List.of(
                "", "not-json", "null", "[]", "{}",
                "{\"code\":0}",
                "{\"code\":0,\"data\":null}",
                "{\"code\":0,\"data\":[]}",
                "{\"code\":0,\"data\":{}}",
                "{\"code\":\"0\",\"data\":" + SKU_DATA + "}",
                "{\"code\":0,\"data\":" + SKU_DATA + "} trailing",
                "{\"code\":0,\"code\":0,\"data\":" + SKU_DATA + "}",
                success("{\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":\"10\",\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":0,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":-1,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":1.5,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":-1,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":2147483648,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":2,\"productStatus\":\"ON\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"SOLD\",\"sellable\":true}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\",\"sellable\":\"true\"}"),
                success("{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
                        + "\"status\":1,\"productStatus\":\"ON\"}"),
                "{\"code\":0,\"data\":{\"id\":10,\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,"
                        + "\"stock\":0,\"status\":1,\"productStatus\":\"ON\",\"sellable\":true}}");
        for (String body : invalid) {
            when(proxy.getSku(10L)).thenReturn(response(200, body));
            assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.getSku(10L));
        }
    }

    /** 商品名称成功正文缺字段或类型不符时不能落到空值模型。 */
    @Test
    void rejectsInvalidProductSuccessPayloads() {
        List<String> invalid = List.of(
                "not-json", "{}", "{\"code\":0,\"data\":null}", "{\"code\":0,\"data\":[]}",
                "{\"code\":0,\"data\":{\"name\":\"测试\"}}",
                "{\"code\":0,\"data\":{\"id\":0,\"name\":\"测试\"}}",
                "{\"code\":0,\"data\":{\"id\":20}}",
                "{\"code\":0,\"data\":{\"id\":20,\"name\":123}}",
                "{\"code\":0,\"data\":{\"id\":\"20\",\"name\":\"测试\"}}",
                "{\"code\":0,\"code\":0,\"data\":{\"id\":20,\"name\":\"测试\"}}");
        for (String body : invalid) {
            when(proxy.getProduct(20L)).thenReturn(response(200, body));
            assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.getProduct(20L));
        }
    }

    /** 扣库存只有 data 是布尔 true 才成功；false/null/缺失/其他类型均按依赖故障拒绝。 */
    @Test
    void refusesAnyDeductResultOtherThanBooleanTrue() {
        List<String> notTrue = List.of(
                "{\"code\":0,\"data\":false}", "{\"code\":0,\"data\":null}",
                "{\"code\":0}", "{\"code\":0,\"data\":1}", "{\"code\":0,\"data\":\"true\"}");
        for (String body : notTrue) {
            when(proxy.deductStock(10L, new StockDeductPayload(2))).thenReturn(response(200, body));
            assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.deductStock(10L, 2));
        }
    }

    /** SKU 200 成功但正文过大时拒绝，避免异常大正文占用内存。 */
    @Test
    void rejectsOversizedSkuBody() {
        String body = success(SKU_DATA) + "x".repeat(ProductProxyConstants.MAX_RESPONSE_BYTES);
        when(proxy.getSku(10L)).thenReturn(response(200, body));

        assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.getSku(10L));
    }

    /** 商品详情有单独的较大上限；超限仍按协议异常拒绝。 */
    @Test
    void rejectsOversizedProductBody() {
        String body = success(PRODUCT_DATA) + "x".repeat(ProductProxyConstants.MAX_PRODUCT_RESPONSE_BYTES);
        when(proxy.getProduct(20L)).thenReturn(response(200, body));

        assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), () -> ability.getProduct(20L));
    }

    /** Feign 异常可能含上游私有内容；转换后异常无 cause 且消息固定。 */
    @Test
    void sanitizesFeignFailure() {
        when(proxy.getSku(10L)).thenThrow(FeignException.errorStatus(
                "getSku", response(503, "upstream-private-detail")));

        BizException failure = assertErrorCode(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(),
                () -> ability.getSku(10L));

        assertNull(failure.getCause());
        assertFalse(failure.getMessage().contains("upstream-private-detail"));
    }

    /** 三个能力的成功与代表性失败路径都应关闭上游响应流。 */
    @Test
    void closesResponsesOnSuccessAndFailure() {
        AtomicBoolean sku = new AtomicBoolean();
        when(proxy.getSku(10L)).thenReturn(responseWithStream(200, success(SKU_DATA), sku));
        ability.getSku(10L);
        assertTrue(sku.get());

        AtomicBoolean product = new AtomicBoolean();
        when(proxy.getProduct(20L)).thenReturn(responseWithStream(503, errorBody(503), product));
        assertThrows(BizException.class, () -> ability.getProduct(20L));
        assertTrue(product.get());

        AtomicBoolean deduct = new AtomicBoolean();
        when(proxy.deductStock(10L, new StockDeductPayload(2)))
                .thenReturn(responseWithStream(200, "{\"code\":0,\"data\":true}", deduct));
        ability.deductStock(10L, 2);
        assertTrue(deduct.get());
    }

    private static String success(String data) {
        return "{\"code\":0,\"message\":\"success\",\"data\":" + data + "}";
    }

    private static String errorBody(int code) {
        return "{\"code\":" + code + ",\"message\":\"upstream detail\",\"data\":null}";
    }

    private Response response(int status, String body) {
        Response.Builder builder = base(status);
        if (body != null) {
            builder.body(body, StandardCharsets.UTF_8);
        }
        return builder.build();
    }

    private Response responseWithStream(int status, String body, AtomicBoolean closed) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ByteArrayInputStream input = new ByteArrayInputStream(bytes) {
            @Override
            public void close() throws IOException {
                closed.set(true);
                super.close();
            }
        };
        return base(status).body(input, bytes.length).build();
    }

    private Response.Builder base(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://unit.test/internal/skus/10",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return Response.builder().status(status).request(request).headers(Map.of());
    }

    private BizException assertError(ErrorCode error, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(error.getCode(), failure.getCode());
        return failure;
    }

    private BizException assertErrorCode(int expectedCode, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(expectedCode, failure.getCode());
        return failure;
    }
}
