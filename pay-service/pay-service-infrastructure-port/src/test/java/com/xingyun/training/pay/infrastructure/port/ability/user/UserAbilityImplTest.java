package com.xingyun.training.pay.infrastructure.port.ability.user;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxyConstants;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 用户域响应防腐测试：只替换通信端口，真实执行原始响应读取、严格解析与失败映射。 */
class UserAbilityImplTest {

    private static final String VALID_BUYER =
            "\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试买家\",\"phone\":\"138****0001\","
                    + "\"status\":1,\"cooperationStatus\":1}";

    private final UserProxy proxy = mock(UserProxy.class);
    private final UserAbilityImpl ability = new UserAbilityImpl(proxy);

    /** 成功保留真实编号与字段，不假定账号编号等于买家编号，忽略未消费字段。 */
    @Test
    void mapsValidBuyerResponse() {
        when(proxy.currentBuyer()).thenReturn(response(200, success(VALID_BUYER)));

        BuyerInfo buyer = ability.currentBuyer();

        assertEquals(200L, buyer.getBuyerId());
        assertEquals(10L, buyer.getAccountId());
        assertEquals("测试买家", buyer.getName());
        assertEquals(1, buyer.getStatus());
        assertEquals(AbilityConstants.FEIGN, ability.provider());
        verify(proxy, times(1)).currentBuyer();
    }

    /** 买家禁用属于业务资格判断，Ability 原样返回 status=0，由领域服务拒绝下单。 */
    @Test
    void keepsDisabledStatusForDomainRule() {
        when(proxy.currentBuyer()).thenReturn(response(200, success(
                "\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":0}")));

        assertEquals(0, ability.currentBuyer().getStatus());
    }

    /** 兼容上游省略 message 的成功信封；支付域不消费 message。 */
    @Test
    void acceptsSuccessWithoutUnconsumedMessage() {
        when(proxy.currentBuyer()).thenReturn(response(200,
                "{\"code\":0," + VALID_BUYER + "}"));

        assertEquals(200L, ability.currentBuyer().getBuyerId());
    }

    /** 上游 401 即使没有可解析正文，也必须优先保留认证失败语义并关闭响应。 */
    @Test
    void preservesUnauthorizedWithoutParsingBody() {
        AtomicBoolean closed = new AtomicBoolean();
        when(proxy.currentBuyer()).thenReturn(responseWithStream(401, "not-json", closed));

        assertError(ErrorCode.UNAUTHORIZED, () -> ability.currentBuyer());

        assertTrue(closed.get());
    }

    /** 403/404、买家不存在/禁用均映射为无权限；其他 HTTP 失败统一依赖故障。 */
    @ParameterizedTest
    @CsvSource({
            "403,403,403",
            "403,2001,403",
            "403,2002,403",
            "404,404,403",
            "404,2001,403",
            "400,400,503",
            "409,409,503",
            "429,429,503",
            "500,500,503",
            "503,503,503",
            // 非 200 且未被本能力认可的状态，即使正文带已知业务码也必须按依赖故障处理。
            "400,2001,503",
            "409,2002,503",
            "429,2001,503",
            "500,2001,503",
            "500,2002,503"
    })
    void mapsHttpAndBusinessFailures(int status, int code, int expectedCode) {
        when(proxy.currentBuyer()).thenReturn(response(status, errorBody(code)));

        assertCode(expectedCode, () -> ability.currentBuyer());
    }

    /** HTTP 200 但业务码表示失败时，同样按契约映射，不把 200 当作成功。 */
    @ParameterizedTest
    @CsvSource({
            "2001,403",
            "2002,403",
            "403,403",
            "404,403",
            "401,401",
            "500,503",
            "9999,503"
    })
    void mapsNonZeroBusinessCodeEvenOnHttp200(int code, int expectedCode) {
        when(proxy.currentBuyer()).thenReturn(response(200, errorBody(code)));

        assertCode(expectedCode, () -> ability.currentBuyer());
    }

    /** HTTP 状态是已知失败，但正文无法被严格识别时，不猜测失败语义。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "not-json", "{}", "{\"code\":\"2001\"}",
            "{\"code\":2001.0}", "{\"code\":2001,\"code\":2001}", "{\"code\":2001} trailing"})
    void rejectsUntrustworthyFailureBody(String body) {
        when(proxy.currentBuyer()).thenReturn(response(403, body));

        assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());
    }

    /** 200 成功正文必须满足所有必填字段的类型、范围与严格 JSON 约束。 */
    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "not-json", "null", "[]", "{}",
            "{\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":null,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":\"0\",\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0.0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":4294967296,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0}",
            "{\"code\":0,\"data\":null}",
            "{\"code\":0,\"data\":[]}",
            "{\"code\":0,\"data\":{}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\"}}",
            "{\"code\":0,\"data\":{\"buyerId\":0,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":-1,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":\"200\",\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200.1,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":123,\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":\"1\"}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":2}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":-1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":true}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1.0}}",
            "{\"code\":0,\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}}",
            "{\"code\":0,\"data\":{\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1}} {}"
    })
    void rejectsInvalidSuccessPayload(String body) {
        when(proxy.currentBuyer()).thenReturn(response(200, body));

        assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());
    }

    /** 缺失响应或成功响应没有正文时不能产生空身份。 */
    @Test
    void rejectsMissingResponseOrBody() {
        when(proxy.currentBuyer()).thenReturn(null, response(200, null));

        assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());
        assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());
    }

    /** 有界读取防御无关大正文；超限按协议异常处理。 */
    @Test
    void rejectsOversizedBody() {
        String one = "\"buyerId\":200,\"accountId\":10,\"name\":\"测试\",\"status\":1";
        String body = "{\"code\":0,\"data\":{" + one + "},\"extra\":\""
                + "x".repeat(UserProxyConstants.MAX_RESPONSE_BYTES) + "\"}";
        when(proxy.currentBuyer()).thenReturn(response(200, body));

        assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());
    }

    /** Feign 异常可能含上游正文或地址；映射后必须丢弃底层异常与 cause。 */
    @Test
    void sanitizesFeignFailure() {
        when(proxy.currentBuyer()).thenThrow(FeignException.errorStatus(
                "currentBuyer", response(503, "upstream-private-detail")));

        BizException failure = assertError(ErrorCode.DEPENDENCY_UNAVAILABLE, () -> ability.currentBuyer());

        assertNull(failure.getCause());
        assertFalse(failure.getMessage().contains("upstream-private-detail"));
    }

    /** 成功、认证失败和依赖故障都不能遗留上游响应资源。 */
    @ParameterizedTest
    @ValueSource(ints = {200, 401, 403, 503})
    void closesResponseOnEveryOutcome(int status) {
        AtomicBoolean closed = new AtomicBoolean();
        String body = status == 200 ? success(VALID_BUYER) : errorBody(status);
        when(proxy.currentBuyer()).thenReturn(responseWithStream(status, body, closed));

        if (status == 200) {
            ability.currentBuyer();
        } else {
            assertThrows(BizException.class, ability::currentBuyer);
        }

        assertTrue(closed.get());
    }

    private static String success(String dataFields) {
        return "{\"code\":0,\"message\":\"success\"," + dataFields + "}";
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
        Request request = Request.create(Request.HttpMethod.GET, "http://unit.test/internal/buyers/current",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return Response.builder().status(status).request(request).headers(Map.of());
    }

    private BizException assertError(ErrorCode error, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(error.getCode(), failure.getCode());
        assertEquals(error.getMessage(), failure.getMessage());
        return failure;
    }

    private void assertCode(int expected, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(expected, failure.getCode());
    }
}
