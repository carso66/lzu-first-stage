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
}
