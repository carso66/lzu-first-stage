package com.xingyun.training.product.infrastructure.port.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * <p> @description 将当前 HTTP 请求的 Authorization 透传到用户服务 Feign 请求。
 * OpenFeign 默认不会携带当前线程请求头，必须显式透传。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Configuration(proxyBeanMethods = false)
public class UserFeignConfiguration {

    /** 鉴权请求头名称。 */
    private static final String TOKEN_HEADER = "Authorization";

    /** 注册鉴权请求头透传拦截器；无请求上下文或有效请求头时跳过。 */
    @Bean
    public RequestInterceptor authorizationForwardingInterceptor() {
        return requestTemplate -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                HttpServletRequest request = attributes.getRequest();
                String authorization = request.getHeader(TOKEN_HEADER);
                if (authorization != null && !authorization.isBlank()) {
                    requestTemplate.header(TOKEN_HEADER, authorization);
                }
            }
        };
    }
}
