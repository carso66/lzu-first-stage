package com.xingyun.training.pay.infrastructure.port.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * <p> @description 将当前 HTTP 请求的 Authorization 透传给上游服务。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
public class AuthorizationInterceptor implements RequestInterceptor {

    /** 仅在当前请求有非空 Authorization 时传递请求头。 */
    @Override
    public void apply(RequestTemplate template) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null && !authorization.isBlank()) {
                template.header(HttpHeaders.AUTHORIZATION, authorization);
            }
        }
    }
}
