package com.xingyun.training.product.infrastructure.port.rpc;

import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** 用户服务 Feign 客户端的专用请求设置。 */
public class UserFeignConfiguration {
    /** 复用当前 HTTP 请求中的登录凭证。 */
    @Bean
    public RequestInterceptor forwardAuthorization() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization != null) {
                    template.header(HttpHeaders.AUTHORIZATION, authorization);
                }
            }
        };
    }

    @Bean
    public Retryer userServiceRetryer() {
        return Retryer.NEVER_RETRY;
    }
}
