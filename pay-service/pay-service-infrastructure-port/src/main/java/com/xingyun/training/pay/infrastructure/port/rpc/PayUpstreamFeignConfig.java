package com.xingyun.training.pay.infrastructure.port.rpc;

import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户域和商品域 Feign 客户端的专用配置。
 * <p>W3 本轮第 8 步新增，仅由指定 Feign 客户端加载。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public class PayUpstreamFeignConfig {

    /**
     * 重点方法：在 Feign 发出请求前，复制当前请求的 {@code Authorization} 请求头。
     *
     * <p>例如买家请求带着 {@code Bearer <token>} 进来，查买家、查 SKU、查商品和扣库存时，
     * 上游都收到同一个凭证。这里每次调用都从当前线程关联的 Servlet 请求读取，
     * 无请求或无凭证时不会从其他请求借用。先移除模板里的同名请求头，避免发出两份凭证。
     *
     * @return 在出站前复制当前凭证的 Feign 拦截器
     */
    @Bean
    public RequestInterceptor upstreamAuthorization() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization != null && !authorization.isBlank()) {
                    template.removeHeader(HttpHeaders.AUTHORIZATION);
                    template.header(HttpHeaders.AUTHORIZATION, authorization);
                }
            }
        };
    }

    /**
     * 禁止 Feign 自动重试。
     * <p>例如商品服务已经扣了 2 件，但连接在返回结果前断开。再次发送同一个扣减请求，
     * 可能再扣 2 件，因此把这次结果留给调用方核对。
     *
     * @return 无重试策略
     */
    @Bean
    public Retryer upstreamRetryer() {
        return Retryer.NEVER_RETRY;
    }

    /**
     * 保留 Feign 默认的连接和读取超时，禁止客户端自动跟随重定向。
     * <p>代理只访问原本配置的用户域或商品域地址，重定向响应交给响应读取器处理。
     *
     * @return 仅访问配置目标地址的请求选项
     */
    @Bean
    public Request.Options upstreamRequestOptions() {
        Request.Options defaults = new Request.Options();
        return new Request.Options(defaults.connectTimeout(), defaults.connectTimeoutUnit(),
                defaults.readTimeout(), defaults.readTimeoutUnit(), false);
    }
}
