package com.xingyun.training.product.infrastructure.port.config;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description Feign 鉴权头透传测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserFeignConfigurationTest {

    private static final String TOKEN_HEADER = "Authorization";

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void forwardsAuthorizationHeaderFromCurrentHttpRequest() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TOKEN_HEADER, "Bearer demo-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        // Act
        new UserFeignConfiguration().authorizationForwardingInterceptor().apply(template);

        // Assert
        assertTrue(template.headers().containsKey(TOKEN_HEADER));
        Collection<String> headers = template.headers().get(TOKEN_HEADER);
        assertEquals("Bearer demo-token", headers.iterator().next());
    }

    @Test
    void skipsHeaderWhenNoRequestContext() {
        // Arrange
        RequestContextHolder.resetRequestAttributes();
        RequestTemplate template = new RequestTemplate();

        // Act
        new UserFeignConfiguration().authorizationForwardingInterceptor().apply(template);

        // Assert
        assertTrue(template.headers().isEmpty());
    }
}
