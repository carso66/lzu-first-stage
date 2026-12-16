package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * <p> @description 为商品接口和交易接口注册鉴权拦截器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final TokenInterceptor tokenInterceptor;

    /** 注入登录拦截器。 */
    public WebMvcConfig(TokenInterceptor tokenInterceptor) {
        this.tokenInterceptor = tokenInterceptor;
    }

    /** 拦截业务和内部接口。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor)
                .addPathPatterns(ProductApiConstants.API_PATH_PATTERN, ProductApiConstants.INTERNAL_PATH_PATTERN);
    }
}
