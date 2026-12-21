package com.xingyun.training.product.infrastructure.port.ability.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxyConstants;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 上游协议防腐测试：模拟原始 HTTP 响应，不 Mock JSON 解析或本域身份构造。 */
class UserAbilityImplTest {

    /** 只替换通信端口，真实执行适配代码。 */
    private final UserProxy proxy = mock(UserProxy.class);
    private final UserAbilityImpl ability = new UserAbilityImpl(proxy);

    /** 成功保留两个真实编号，不读取 message 中的任何身份信息。 */
    @Test
    void returnsExactIdentityForValidResponse() {
        // Arrange：两类编号不相同。
        when(proxy.currentSeller()).thenReturn(response(200,
                "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}"));
        // Act：解析上游精简响应。
        SellerIdentity identity = ability.currentSeller(10L);
        // Assert：不假定 userId/sellerId 相等，不重复调用代理。
        assertEquals(SellerIdentity.of(10L, 200L), identity);
        assertEquals(AbilityConstants.FEIGN, ability.provider());
        verify(proxy, times(1)).currentSeller();
    }

    /** 当前登录编号不完整时先拒绝，不发无意义的上游请求。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void rejectsMissingLoginIdentity(Long accountId) {
        // Arrange / Act / Assert：只测试本地调用边界。
        assertError(ErrorCode.UNAUTHORIZED, () -> ability.currentSeller(accountId));
        verifyNoInteractions(proxy);
    }

    /** 认证/权限由 HTTP 状态确定，不把上游响应正文或错误消息透传给客户端。 */
    @ParameterizedTest
    @ValueSource(ints = {401, 403})
    void preservesUnauthorizedAndForbidden(int status) {
        // Arrange：错误正文可以不是 JSON，仍按可信 HTTP 拒绝状态处理。
        when(proxy.currentSeller()).thenReturn(response(status, "上游敏感细节，不应向外输出"));
        // Act / Assert：保持认证/权限语义，统一使用本域固定消息。
        assertError(status == 401 ? ErrorCode.UNAUTHORIZED : ErrorCode.FORBIDDEN,
                () -> ability.currentSeller(10L));
    }

    /** 不符合窄契约的其他状态都不能误判为客户端输入错误或有效身份。 */
    @ParameterizedTest
    @ValueSource(ints = {201, 204, 301, 302, 307, 400, 404, 429, 500, 502, 503})
    void rejectsUnexpectedHttpStatus(int status) {
        // Arrange：即使正文假装成功或带其他错误码，也不能覆盖 HTTP 故障。
        when(proxy.currentSeller()).thenReturn(response(status,
                "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200}}"));
        // Act / Assert：明确依赖故障，不降级为有效身份。
        assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
    }

    /** 200 并不等于可相信：缺失、类型错误、小数、溢出、重复字段及错账号都拒绝。 */
    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "not-json", "null", "[]", "{}",
            "{\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":null,\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":\"0\",\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":0.0,\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":401,\"data\":null}", "{\"code\":403,\"data\":null}",
            "{\"code\":4294967296,\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":0}", "{\"code\":0,\"data\":null}", "{\"code\":0,\"data\":[]}",
            "{\"code\":0,\"data\":{}}",
            "{\"code\":0,\"data\":{\"accountId\":10}}",
            "{\"code\":0,\"data\":{\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":null}}",
            "{\"code\":0,\"data\":{\"accountId\":11,\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":\"10\",\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":\"200\"}}",
            "{\"code\":0,\"data\":{\"accountId\":10.1,\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200.1}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":true}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":0}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":-1}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":9223372036854775808}}",
            "{\"code\":0,\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":11,\"accountId\":10,\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200}} {}"
    })
    void rejectsUntrustworthySuccessPayload(String body) {
        // Arrange：HTTP 虽为 200，但协议或身份结果不可信。
        when(proxy.currentSeller()).thenReturn(response(200, body));
        // Act / Assert：不能被全局 Jackson 的宽松类型转换或 int 默认值蒙混过关。
        assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
    }

    /** 远程返回无响应或无正文时，不能产生成功的 null 身份。 */
    @Test
    void rejectsMissingResponseOrBody() {
        // Arrange：先无响应，再无正文。
        when(proxy.currentSeller()).thenReturn(null, response(200, null));
        // Act / Assert：两种情况都明确依赖失败。
        assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
        assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
    }

    /** 小身份响应设置合理读取上限，防止意外大正文无限占用内存。 */
    @Test
    void rejectsOversizedBody() {
        // Arrange：即使是合法 JSON，也不应无限读取与身份无关的附加数据。
        String body = "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200},\"extra\":\""
                + "x".repeat(UserProxyConstants.MAX_RESPONSE_BYTES) + "\"}";
        when(proxy.currentSeller()).thenReturn(response(200, body));
        // Act / Assert：受控拒绝，不输出大正文。
        assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
    }

    /** 网络层抛出的异常不能连带上游请求/响应信息传入全局异常日志。 */
    @Test
    void sanitizesFeignFailure() {
        // Arrange：底层异常正文含不应向外暴露的字符串。
        FeignException failure = FeignException.errorStatus("currentSeller", response(503, "upstream-private-detail"));
        when(proxy.currentSeller()).thenThrow(failure);
        // Act / Assert：丢弃底层含正文异常，使用固定本域消息且不带该 cause。
        BizException mapped = assertError(ErrorCode.USER_SERVICE_UNAVAILABLE, () -> ability.currentSeller(10L));
        assertNull(mapped.getCause());
        assertFalse(mapped.getMessage().contains("upstream-private-detail"));
    }

    /** 即使 403、503 或正常成功，响应资源也必须关闭。 */
    @ParameterizedTest
    @ValueSource(ints = {200, 403, 503})
    void closesResponseOnSuccessAndFailure(int status) {
        // Arrange：流关闭标记独立于 JSON 内容。
        AtomicBoolean closed = new AtomicBoolean();
        ByteArrayInputStream input = new ByteArrayInputStream(
                "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200}}".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public void close() throws IOException {
                closed.set(true);
                super.close();
            }
        };
        when(proxy.currentSeller()).thenReturn(base(status).body(input, null).build());
        // Act：成功或失败均退出响应资源作用域。
        if (status == 200) {
            ability.currentSeller(10L);
        } else {
            assertThrows(BizException.class, () -> ability.currentSeller(10L));
        }
        // Assert：没有遗留上游响应流。
        assertTrue(closed.get());
    }

    /** 构造独立的原始 Feign 响应，不包含真实 Token 或地址。 */
    private Response response(int status, String body) {
        Response.Builder builder = base(status);
        if (body != null) {
            builder.body(body, StandardCharsets.UTF_8);
        }
        return builder.build();
    }

    /** 远程异常构造需要请求元数据，使用固定的非业务测试地址。 */
    private Response.Builder base(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://unit.test/internal/sellers/current",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return Response.builder().status(status).request(request).headers(Map.of());
    }

    /** 精确断言本域错误码和固定消息，而不是任何异常均算通过。 */
    private BizException assertError(ErrorCode error, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(error.getCode(), failure.getCode());
        assertEquals(error.getMessage(), failure.getMessage());
        return failure;
    }
}
