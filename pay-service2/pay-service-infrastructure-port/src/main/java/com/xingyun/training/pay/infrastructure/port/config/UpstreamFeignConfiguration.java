package com.xingyun.training.pay.infrastructure.port.config;

import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.context.annotation.Bean;

/**
 * <p> @description 支付服务的上游 Feign 客户端配置。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
public class UpstreamFeignConfiguration {

    /** 注册当前请求的凭证透传。 */
    @Bean
    public RequestInterceptor upstreamAuthorizationInterceptor() {
        return new AuthorizationInterceptor();
    }

    /** 禁用自动重试，避免结果未知时重复扣减或回补库存。 */
    @Bean
    public Retryer upstreamRetryer() {
        return Retryer.NEVER_RETRY;
    }
}
