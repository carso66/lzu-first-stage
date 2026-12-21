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

    /** 文档标题与用户域保持同一命名风格。 */
    private static final String API_TITLE = "product-service · 商品域 API";

    /** 当前训练项目的接口文档版本。 */
    private static final String API_VERSION = "1.0.0";

    /** 首页快速联调指引，使用Markdown分步展示，并明确两个服务分别完成的操作。 */
    private static final String API_DESCRIPTION = """
            第一阶段训练商品服务接口文档，包含类目、属性模板、商品与内部 SKU 接口。

            **W2 推荐联调顺序：**

            1. 在用户服务（8081）调用 `POST /api/sellers/register` 注册卖家，再调用 `POST /api/accounts/login` 获取 JWT Token。
            2. 回到本商品服务页面，点击右上角 **Authorize** 粘贴 Token（无需手写 `Bearer` 前缀）。
            3. 调用 `POST /api/categories` 创建类目，记录类目编号；再调用 `POST /api/attribute-templates` 配置该类目的属性模板。
            4. 调用 `POST /api/products` 发布商品，填写实际类目编号、必填属性和 SKU；初始状态为 `DRAFT`，记录返回的商品编号和 `skus` 中的 SKU 编号。
            5. 调用 `GET /api/products/{id}`、`GET /api/products/page` 查看商品，再调用 `PUT /api/products/{id}/on` 上架（无请求体）。
            6. 调用 `GET /internal/skus/{skuId}` 查看可售性，再调用 `POST /internal/skus/{skuId}/deduct`，请求体示例：`{"quantity":1}`；重新查询确认库存减少。
            7. 调用 `PUT /api/products/{id}/off` 下架（无请求体）；此后 SKU 仍可查询，但 `sellable=false`，扣库存返回 403。

            **注意：** 未鉴权返回 401；类目/模板维护和商品发布、上下架需要卖家角色，上下架仅限商品所属卖家。
            发布与上下架还会实时校验账号、卖家档案均启用，请确保商品服务能正常调用用户服务。
            商品编号与 SKU 编号请分别取实际返回值；库存不足返回 409（业务码 4202），扣库存没有幂等键，重复成功调用会再次扣减。
            """;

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
     * @return OpenAPI 文档配置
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
                .info(new Info().title(API_TITLE).version(API_VERSION).description(API_DESCRIPTION))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement()
                        .addList(SECURITY_SCHEME_NAME));
    }
}
