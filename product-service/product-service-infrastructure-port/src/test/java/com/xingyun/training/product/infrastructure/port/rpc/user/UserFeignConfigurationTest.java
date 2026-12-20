package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import feign.Logger;
import feign.Request;
import feign.RequestTemplate;
import feign.Retryer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 客户端配置单测：验证原头透传、无身份拒绝和不可静默重试的默认配置。 */
class UserFeignConfigurationTest {

    /** 手动创建子配置，测试不启动 Feign 或 Spring。 */
    private final UserFeignConfiguration configuration = new UserFeignConfiguration();

    /** 每组都清理请求上下文，避免测试间残留上次认证头。 */
    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 认证头按原请求逐次读取，且不会叠加已有头或沿用上一用户。 */
    @Test
    void replacesHeaderWithEachOriginalRequest() {
        // Arrange：模板里原有一个不应保留的认证头。
        RequestTemplate template = new RequestTemplate();
        template.header(UserProxyConstants.AUTHORIZATION, "Bearer stale-test-value");
        bind("Bearer first-test-value");
        // Act：第一次和第二次调用分别取本次请求头。
        var interceptor = configuration.userAuthorizationInterceptor();
        interceptor.apply(template);
        assertEquals(List.of("Bearer first-test-value"),
                List.copyOf(template.headers().get(UserProxyConstants.AUTHORIZATION)));
        bind("Bearer second-test-value");
        interceptor.apply(template);
        // Assert：只有第二份原请求头，没有跨请求缓存或重复发送。
        assertEquals(List.of("Bearer second-test-value"),
                List.copyOf(template.headers().get(UserProxyConstants.AUTHORIZATION)));
    }

    /** 没有请求上下文时不生成系统 Token，也不允许后台调用假扮已登录用户。 */
    @Test
    void rejectsMissingRequestContext() {
        // Arrange：明确无 Web 请求。
        RequestContextHolder.resetRequestAttributes();
        // Act / Assert：固定本域未登录错误。
        assertUnauthorized();
    }

    /** 缺失或空认证头不能向用户域发送。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Basic invalid", "Bearer ", "Bearer   "})
    void rejectsMissingOrEmptyBearerHeader(String header) {
        // Arrange：绑定本次请求，认证头单独控制。
        bind(header);
        // Act / Assert：拒绝，不能以模板上旧认证头兜底。
        assertUnauthorized();
    }

    /** 初始超时遵循负责人确认，禁止重定向、重试和请求正文日志。 */
    @Test
    void appliesApprovedTimeoutAndSafetyDefaults() {
        // Arrange / Act：与生产 @Value 默认值保持一致。
        Request.Options options = configuration.userRequestOptions(2000, 3000);
        // Assert：具体配置必须可检查，不能只在文档中声称禁用。
        assertEquals(2000, options.connectTimeoutMillis());
        assertEquals(3000, options.readTimeoutMillis());
        assertFalse(options.isFollowRedirects());
        assertSame(Retryer.NEVER_RETRY, configuration.userRetryer());
        assertEquals(Logger.Level.NONE, configuration.userFeignLogLevel());
    }

    /** 非正超时是装配错误，不能变成无限等待或静默使用另一个默认值。 */
    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveTimeouts(int timeout) {
        // Arrange / Act / Assert：分别破坏连接和读取超时。
        assertThrows(IllegalArgumentException.class, () -> configuration.userRequestOptions(timeout, 3000));
        assertThrows(IllegalArgumentException.class, () -> configuration.userRequestOptions(2000, timeout));
    }

    /** 绑定测试专用请求，不存储任何真实登录凭证。 */
    private void bind(String header) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader(UserProxyConstants.AUTHORIZATION, header);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    /** 精确断言身份拒绝，而不是只验证出现了异常。 */
    private void assertUnauthorized() {
        BizException failure = assertThrows(BizException.class,
                () -> configuration.userAuthorizationInterceptor().apply(new RequestTemplate()));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), failure.getCode());
    }
}
