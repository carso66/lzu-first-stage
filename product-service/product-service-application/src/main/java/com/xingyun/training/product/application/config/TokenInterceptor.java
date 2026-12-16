package com.xingyun.training.product.application.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.application.ability.TokenAbilityProvider;
import com.xingyun.training.product.common.domain.constants.AuthConstants;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.util.ResponseUtil;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * <p> @description 登录 token 拦截器：校验 Bearer token 并写入上下文。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Component
public class TokenInterceptor implements HandlerInterceptor {

    /** Token 能力提供者，用于解析 token */
    private final TokenAbilityProvider tokenAbilityProvider;
    /** JSON 序列化，用于统一未登录响应 */
    private final ObjectMapper objectMapper;

    /** 注入令牌能力与 JSON 序列化器。 */
    public TokenInterceptor(TokenAbilityProvider tokenAbilityProvider, ObjectMapper objectMapper) {
        this.tokenAbilityProvider = tokenAbilityProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 校验 Authorization: Bearer <token>，成功后将登录用户放入 UserContextHolder。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (AuthConstants.HTTP_METHOD_OPTIONS.equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader(AuthConstants.TOKEN_HEADER);
        if (authorization == null || !authorization.startsWith(AuthConstants.BEARER_PREFIX)) {
            writeUnauthorized(response);
            return false;
        }
        var tokenAbility = tokenAbilityProvider.getDefault();
        try {
            UserContext userContext = tokenAbility.parse(
                    authorization.substring(AuthConstants.BEARER_PREFIX_LENGTH));
            UserContextHolder.set(userContext);
            return true;
        } catch (Exception e) {
            writeUnauthorized(response);
            return false;
        }
    }

    /**
     * 请求结束必须清理 ThreadLocal，避免线程复用导致串号。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContextHolder.clear();
    }

    /**
     * 统一写出未登录响应，不拼接 JSON 字符串。
     */
    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(AuthConstants.CONTENT_TYPE_JSON_UTF8);
        objectMapper.writeValue(response.getWriter(),
                ResponseUtil.error(ProductServiceErrorCode.UNAUTHORIZED));
    }
}
