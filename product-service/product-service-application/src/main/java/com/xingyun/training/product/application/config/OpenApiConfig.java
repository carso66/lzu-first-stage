package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI / Swagger 配置：定义文档元信息与全局 Bearer JWT 鉴权方案。 */
@Configuration
public class OpenApiConfig {

    /** 文档标题 */
    private static final String API_TITLE = "product-service · 商品域 API";
    /** 文档版本 */
    private static final String API_VERSION = "1.0.0";
    /** 文档说明（含联调指引） */
    private static final String API_DESCRIPTION = "第一阶段训练商品服务接口文档。"
            + "联调顺序：1) 先在 user-service 调用 POST /api/accounts/login 获取 JWT Token；"
            + "2) 点击右上角 Authorize 粘贴 Token（无需手写 Bearer 前缀）；"
            + "3) 再调用商品接口（未鉴权返回 401）。";
    /** Bearer 认证说明 */
    private static final String SECURITY_SCHEME_DESCRIPTION = "输入 user-service 登录接口返回的 JWT Token（无需手写 Bearer 前缀）";

    @Bean
    public OpenAPI productServiceOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .name(AuthConstants.TOKEN_HEADER)
                .type(SecurityScheme.Type.HTTP)
                .scheme(AuthConstants.OPENAPI_BEARER_SCHEME)
                .bearerFormat(AuthConstants.OPENAPI_BEARER_FORMAT)
                .description(SECURITY_SCHEME_DESCRIPTION);
        return new OpenAPI()
                .info(new Info()
                        .title(API_TITLE)
                        .version(API_VERSION)
                        .description(API_DESCRIPTION))
                .components(new Components()
                        .addSecuritySchemes(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement()
                        .addList(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME));
    }
}
