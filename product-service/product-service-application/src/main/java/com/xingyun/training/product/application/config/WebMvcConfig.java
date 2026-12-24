package com.xingyun.training.product.application.config;

import com.xingyun.training.product.application.security.InternalRoleInterceptor;
import com.xingyun.training.product.application.security.TokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * <p> @description Web/异常配置。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final TokenInterceptor tokenInterceptor;
    private final InternalRoleInterceptor internalRoleInterceptor;

    public WebMvcConfig(TokenInterceptor tokenInterceptor, InternalRoleInterceptor internalRoleInterceptor) {
        this.tokenInterceptor = tokenInterceptor;
        this.internalRoleInterceptor = internalRoleInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor)
                .addPathPatterns("/api/**", "/internal/**");
        registry.addInterceptor(internalRoleInterceptor)
                .addPathPatterns("/internal/**");
    }
}
