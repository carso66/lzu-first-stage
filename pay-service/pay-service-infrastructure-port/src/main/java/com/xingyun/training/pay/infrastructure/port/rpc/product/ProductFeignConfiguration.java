package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import feign.Logger;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.concurrent.TimeUnit;

/**
 * 仅供 ProductProxy 的 Feign 子上下文使用，刻意不标 @Configuration，避免被全局组件扫描。
 * 原 Token 只发给目标商品服务；无请求上下文时拒绝，不缓存请求头或伪造系统身份。
 */
public class ProductFeignConfiguration {

    /** 每次请求动态取原 Authorization，不写日志、不保存在共享字段里。 */
    @Bean
    public RequestInterceptor productAuthorizationInterceptor() {
        return template -> {
            if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            String authorization = attributes.getRequest().getHeader(ProductProxyConstants.AUTHORIZATION);
            if (authorization == null || !authorization.startsWith(ProductProxyConstants.BEARER_PREFIX)
                    || authorization.substring(ProductProxyConstants.BEARER_PREFIX.length()).isBlank()) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            // 先清理同名头，保证只发送原请求的一份认证信息。
            template.removeHeader(ProductProxyConstants.AUTHORIZATION);
            template.header(ProductProxyConstants.AUTHORIZATION, authorization);
        };
    }

    /**
     * 连接/读取超时沿用 Feign 默认值 10s/60s，不在支付域做超时调优；
     * 显式关闭重定向跟随，以免把认证信息发送给非目标地址。
     */
    @Bean
    public Request.Options productRequestOptions() {
        return new Request.Options(10, TimeUnit.SECONDS, 60, TimeUnit.SECONDS, false);
    }

    /** 不自动重试：查询可安全重试也不悄悄重试，扣库存重复请求会重复扣减。 */
    @Bean
    public Retryer productRetryer() {
        return Retryer.NEVER_RETRY;
    }

    /** 不输出可能含 Authorization 的原请求/响应日志。 */
    @Bean
    public Logger.Level productFeignLogLevel() {
        return Logger.Level.NONE;
    }
}
