package com.xingyun.training.product.infrastructure.port.config;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * <p> @description 将当前 HTTP 请求的 Authorization 透传至用户服务 Feign 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@Configuration(proxyBeanMethods = false)
public class UserFeignConfiguration {

    /** 注册鉴权请求头透传拦截器，无请求上下文或有效请求头时跳过。 */
    @Bean
    public RequestInterceptor authorizationForwardingInterceptor() {
        return requestTemplate -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                HttpServletRequest request = attributes.getRequest();
                String authorization = request.getHeader(AuthConstants.TOKEN_HEADER);
                if (authorization != null && !authorization.isBlank()) {
                    requestTemplate.header(AuthConstants.TOKEN_HEADER, authorization);
                }
            }
        };
    }
}
