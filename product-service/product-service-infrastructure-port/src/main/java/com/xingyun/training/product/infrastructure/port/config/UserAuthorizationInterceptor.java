package com.xingyun.training.product.infrastructure.port.config;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * <p> @description 为卖家 Feign 客户端透传当前 HTTP 请求的 Authorization。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
public class UserAuthorizationInterceptor implements RequestInterceptor {

    /** 无请求上下文或有效请求头时跳过透传。 */
    @Override
    public void apply(RequestTemplate requestTemplate) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String authorization = request.getHeader(AuthConstants.TOKEN_HEADER);
            if (authorization != null && !authorization.isBlank()) {
                requestTemplate.header(AuthConstants.TOKEN_HEADER, authorization);
            }
        }
    }
}
