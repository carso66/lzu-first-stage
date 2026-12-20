package com.xingyun.training.product.infrastructure.port.rpc.user;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户服务 Feign 客户端配置。
 */
public class UserFeignConfig {

    /**
     * 将当前请求的 Authorization 请求头透传给用户服务。
     */
    @Bean
    public RequestInterceptor tokenRelayInterceptor() {

        return template -> {

            RequestAttributes attributes =
                    RequestContextHolder.getRequestAttributes();

            if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
                return;
            }

            String authorization = servletAttributes
                    .getRequest()
                    .getHeader(HttpHeaders.AUTHORIZATION);

            if (StringUtils.hasText(authorization)) {

                template.header(
                        HttpHeaders.AUTHORIZATION,
                        authorization
                );
            }
        };
    }
}