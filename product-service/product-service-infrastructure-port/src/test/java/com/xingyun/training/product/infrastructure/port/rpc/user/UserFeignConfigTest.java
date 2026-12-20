package com.xingyun.training.product.infrastructure.port.rpc.user;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 8.6 检查原始请求头是否进入 Feign 请求，不发网络请求。 */
class UserFeignConfigTest {

    private final RequestInterceptor interceptor = new UserFeignConfig().tokenRelayInterceptor();

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private RequestTemplate relay(String authorization) {
        MockHttpServletRequest incoming = new MockHttpServletRequest();
        if (authorization != null) {
            incoming.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(incoming));

        RequestTemplate outgoing = new RequestTemplate();
        interceptor.apply(outgoing);
        return outgoing;
    }

    @Test
    void shouldRelayBearerHeaderExactlyOnce() {
        RequestTemplate outgoing = relay("Bearer demo-token");
        assertEquals(List.of("Bearer demo-token"),
                List.copyOf(outgoing.headers().get(HttpHeaders.AUTHORIZATION)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void shouldSkipMissingAndBlankHeader(String value) {
        assertFalse(relay(value).headers().containsKey(HttpHeaders.AUTHORIZATION));
    }

    @Test
    void shouldSkipWhenNoHttpRequest() {
        RequestContextHolder.resetRequestAttributes();
        RequestTemplate outgoing = new RequestTemplate();
        interceptor.apply(outgoing);
        assertFalse(outgoing.headers().containsKey(HttpHeaders.AUTHORIZATION));
    }
}