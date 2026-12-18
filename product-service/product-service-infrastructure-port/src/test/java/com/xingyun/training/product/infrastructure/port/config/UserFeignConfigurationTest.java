package com.xingyun.training.product.infrastructure.port.config;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 验证用户服务 Feign 请求透传当前请求的鉴权头。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
class UserFeignConfigurationTest {

    /** 清理请求上下文，隔离各测试的线程状态。 */
    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 当前请求的 Authorization 应完整传递至 Feign 请求。 */
    @Test
    void forwardsAuthorizationHeaderFromCurrentHttpRequest() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthConstants.TOKEN_HEADER, "Bearer demo-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        RequestTemplate template = new RequestTemplate();

        // Act
        new UserFeignConfiguration().authorizationForwardingInterceptor().apply(template);

        // Assert
        assertTrue(template.headers().containsKey(AuthConstants.TOKEN_HEADER));
        Collection<String> headers = template.headers().get(AuthConstants.TOKEN_HEADER);
        assertEquals("Bearer demo-token", headers.iterator().next());
    }

    /** 无 HTTP 请求上下文时跳过透传，不抛出异常。 */
    @Test
    void skipsForwardingWhenRequestContextIsMissing() {
        // Arrange
        RequestTemplate template = new RequestTemplate();

        // Act
        new UserFeignConfiguration().authorizationForwardingInterceptor().apply(template);

        // Assert
        assertFalse(template.headers().containsKey(AuthConstants.TOKEN_HEADER));
    }

    /** 入站请求缺失或为空白 Authorization 时不写入下游请求头。 */
    @Test
    void skipsForwardingWhenAuthorizationHeaderIsMissingOrBlank() {
        // Arrange
        MockHttpServletRequest missingHeaderRequest = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(missingHeaderRequest));
        RequestTemplate templateWithoutHeader = new RequestTemplate();

        MockHttpServletRequest blankHeaderRequest = new MockHttpServletRequest();
        blankHeaderRequest.addHeader(AuthConstants.TOKEN_HEADER, "   ");
        RequestTemplate templateWithBlankHeader = new RequestTemplate();

        var interceptor = new UserFeignConfiguration().authorizationForwardingInterceptor();

        // Act
        interceptor.apply(templateWithoutHeader);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(blankHeaderRequest));
        interceptor.apply(templateWithBlankHeader);

        // Assert
        assertFalse(templateWithoutHeader.headers().containsKey(AuthConstants.TOKEN_HEADER));
        assertFalse(templateWithBlankHeader.headers().containsKey(AuthConstants.TOKEN_HEADER));
    }
}
