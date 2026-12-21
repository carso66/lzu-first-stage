package com.xingyun.training.product.application.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p> @description OpenAPI / Swagger 配置：定义文档元信息与全局 Bearer JWT 鉴权方案。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";
    private static final String TOKEN_HEADER = "Authorization";

    @Bean
    public OpenAPI productServiceOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .name(TOKEN_HEADER)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("输入 user-service 登录接口返回的 JWT Token（无需手写 Bearer 前缀）");
        return new OpenAPI()
                .info(new Info()
                        .title("product-service · 商品域 API")
                        .version("1.0.0")
                        .description("W2 商品域接口文档：类目、属性模板、商品/SKU、上下架与内部扣库存。"
                                + "推荐联调顺序：注册并登录卖家 → 获取 Token → Authorize 粘贴 Token → "
                                + "新增类目/属性模板 → 发布商品 → 上架 → 查询并扣减 SKU 库存 → 下架后验证 4202。"))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
