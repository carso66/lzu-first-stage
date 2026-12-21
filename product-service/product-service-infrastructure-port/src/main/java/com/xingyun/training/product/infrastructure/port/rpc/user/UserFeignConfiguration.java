package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.concurrent.TimeUnit;

/**
 * 仅供 UserProxy 的 Feign 子上下文使用，刻意不标 @Configuration，避免被全局组件扫描。
 * 原 Token 只发给目标用户服务；无请求上下文时拒绝，不缓存请求头或伪造系统身份。
 */
public class UserFeignConfiguration {

    /** 每次请求动态取原 Authorization，不写日志、不保存在共享字段里。 */
    @Bean
    public RequestInterceptor userAuthorizationInterceptor() {
        return template -> {
            if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            String authorization = attributes.getRequest().getHeader(UserProxyConstants.AUTHORIZATION);
            if (authorization == null || !authorization.startsWith(UserProxyConstants.BEARER_PREFIX)
                    || authorization.substring(UserProxyConstants.BEARER_PREFIX.length()).isBlank()) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            // 先清理同名头，保证只发送原请求的一份认证信息。
            template.removeHeader(UserProxyConstants.AUTHORIZATION);
            template.header(UserProxyConstants.AUTHORIZATION, authorization);
        };
    }

    /** 可配置连接/读取超时；禁止跟随重定向，以免将认证信息发送给非目标地址。 */
    @Bean
    public Request.Options userRequestOptions(
            @Value("${app.user-service.connect-timeout-ms:2000}") int connectTimeout,
            @Value("${app.user-service.read-timeout-ms:3000}") int readTimeout) {
        if (connectTimeout <= 0 || readTimeout <= 0) {
            throw new IllegalArgumentException("用户服务连接和读取超时必须为正数");
        }
        return new Request.Options(connectTimeout, TimeUnit.MILLISECONDS,
                readTimeout, TimeUnit.MILLISECONDS, false);
    }

    /** 按负责人确认禁用自动重试，不对超时或拒绝请求偷偷重复调用。 */
    @Bean
    public Retryer userRetryer() {
        return Retryer.NEVER_RETRY;
    }

    /** 不输出含 Authorization 的 Feign 请求/响应日志。 */
    @Bean
    public Logger.Level userFeignLogLevel() {
        return Logger.Level.NONE;
    }
}
