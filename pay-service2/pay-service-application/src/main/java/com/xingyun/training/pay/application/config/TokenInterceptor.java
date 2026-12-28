package com.xingyun.training.pay.application.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.application.ability.TokenAbilityProvider;
import com.xingyun.training.pay.common.domain.constants.AuthConstants;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.util.ResponseUtil;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * <p> @description 校验买家凭证并管理登录上下文，同时控制模拟支付回调入口。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Component
public class TokenInterceptor implements HandlerInterceptor {

    private final TokenAbilityProvider tokenAbilityProvider;
    private final ObjectMapper objectMapper;
    private final boolean mockCallbackEnabled;

    /** 注入凭证解析能力、响应序列化组件与模拟回调开关。 */
    public TokenInterceptor(TokenAbilityProvider tokenAbilityProvider, ObjectMapper objectMapper,
                            @Value("${app.payment.mock-callback-enabled:false}") boolean mockCallbackEnabled) {
        this.tokenAbilityProvider = tokenAbilityProvider;
        this.objectMapper = objectMapper;
        this.mockCallbackEnabled = mockCallbackEnabled;
    }

    /** 放行预检请求和已启用的模拟回调，对买家请求校验凭证并写入上下文。 */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.name().equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (HttpMethod.POST.matches(request.getMethod())
                && PayApiConstants.PAYMENT_MOCK_SUCCESS.equals(
                        request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE))) {
            if (!mockCallbackEnabled) {
                throw new BizException(PayServiceErrorCode.NOT_FOUND);
            }
            return true;
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(AuthConstants.BEARER_PREFIX)) {
            writeUnauthorized(response, "缺少 token");
            return false;
        }
        try {
            UserContext loginUser = tokenAbilityProvider.getDefault().parse(
                    authorization.substring(AuthConstants.BEARER_PREFIX.length()));
            UserContextHolder.set(loginUser);
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, "token 无效或已过期");
            return false;
        }
    }

    /** 请求结束后清理登录上下文，避免线程复用时串用身份。 */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContextHolder.clear();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(),
                ResponseUtil.error(PayServiceErrorCode.UNAUTHORIZED.getCode(), message));
    }
}
