package com.xingyun.training.product.infrastructure.port.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * <p> @description OpenFeign 请求头透传：把当前 HTTP 请求的 Authorization 带给下游；
 * <p> Feign 默认不带当前线程的请求头，不透传会导致下游返回 401。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

    /** 鉴权请求头名 */
    private static final String AUTHORIZATION = "Authorization";

    /**
     * 从当前请求上下文读取 Bearer Token 并写入下游请求；无上下文或无 Token 时保持原样。
     */
    @Override
    public void apply(RequestTemplate template) {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return;
        }
        String authorization = servletAttributes.getRequest().getHeader(AUTHORIZATION);
        if (authorization == null || authorization.isBlank()) {
            return;
        }
        template.header(AUTHORIZATION, authorization);
    }
}
