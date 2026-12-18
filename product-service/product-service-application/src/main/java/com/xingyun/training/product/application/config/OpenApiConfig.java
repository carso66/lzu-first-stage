package com.xingyun.training.product.application.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 商品服务接口文档配置，支持通过 Swagger 携带 JWT
 *
 * @author 令小刚
 */
@Configuration
public class OpenApiConfig {

    /** 安全方案名称，定义和引用时必须一致 */
    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    /** Token 使用的 HTTP 请求头 */
    private static final String TOKEN_HEADER = "Authorization";

    /** OpenAPI 规定的 HTTP Bearer 认证方案名称 */
    private static final String BEARER_SCHEME = "bearer";

    /** Token 格式说明 */
    private static final String TOKEN_FORMAT = "JWT";

    /**
     * 注册商品服务文档和默认的 Bearer 认证要求。
     *
     * @return OpenAI 文档配置
     */
    @Bean
    public OpenAPI productServiceOpenApi() {

        // 告诉 Swagger 使用 HTTP Bearer 方式发送 Token
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme(BEARER_SCHEME)
                .bearerFormat(TOKEN_FORMAT)
                .name(TOKEN_HEADER)
                .description("输入登录返回的 Token，不需要手写 Bearer 前缀");

        // 注册认证方案，并将其应用到文档中的接口
        return new OpenAPI()
                .info(new Info().title("商品服务 API"))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement()
                        .addList(SECURITY_SCHEME_NAME));
    }
}