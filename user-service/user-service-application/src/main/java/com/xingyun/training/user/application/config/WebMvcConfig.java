package com.xingyun.training.user.application.config;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * <p> @description Web MVC 配置：注册拦截器与接口放行白名单。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /** 登录 token 拦截器 */
    private final TokenInterceptor tokenInterceptor;

    public WebMvcConfig(TokenInterceptor tokenInterceptor) {
        this.tokenInterceptor = tokenInterceptor;
    }

    /** 注册登录拦截器并配置免鉴权白名单路径。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor)
                .addPathPatterns(UserApiConstants.API_PATH_PATTERN,
                        UserApiConstants.INTERNAL_PATH_PATTERN)
                .excludePathPatterns(
                        UserApiConstants.ACCOUNT_LOGIN,
                        UserApiConstants.ACCOUNT_SMS_CODE,
                        UserApiConstants.BUYER_REGISTER,
                        UserApiConstants.SELLER_REGISTER
                );
    }
}
