package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * <p> @description 为支付业务路由注册登录拦截器。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final TokenInterceptor tokenInterceptor;

    /** 注入用于业务路由的登录拦截器。 */
    public WebMvcConfig(TokenInterceptor tokenInterceptor) {
        this.tokenInterceptor = tokenInterceptor;
    }

    /** 注册支付业务路由的登录鉴权。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor).addPathPatterns(PayApiConstants.AUTHENTICATED_PATH_PATTERN);
    }
}
