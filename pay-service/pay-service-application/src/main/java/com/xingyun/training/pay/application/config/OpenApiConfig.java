package com.xingyun.training.pay.application.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 支付服务接口文档配置：中文说明与统一 Bearer JWT 安全方案。
 */
@Configuration
public class OpenApiConfig {

    /** 文档标题与其它领域服务保持同一命名风格。 */
    private static final String API_TITLE = "pay-service · 支付域 API";

    /** 当前接口文档版本。 */
    private static final String API_VERSION = "1.0.0";

    /** 安全方案名称，定义和引用必须一致。 */
    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    /** JWT 请求头名称。 */
    private static final String TOKEN_HEADER = "Authorization";

    /** 首页联调指引；仅说明当前已开放的六个业务接口，不把选修取消列为可用能力。 */
    private static final String API_DESCRIPTION = """
            第一阶段训练支付服务接口文档，包含下单、订单详情、我的订单分页、发起支付、支付单详情和模拟支付成功。

            **W3 推荐联调顺序：**

            1. 先在用户域登录买家账号并确认买家档案启用，取得 JWT Token。
            2. 从商品域取得可售 SKU 编号；点击本页右上角 **Authorize** 粘贴 Token（无需手写 `Bearer` 前缀）。
            3. 调用 `POST /api/orders`，请求体示例：`{"items":[{"skuId":1,"quantity":2}]}`；记录返回的 `orderNo`、金额和商品快照。
            4. 调用 `GET /api/orders/{orderNo}` 或 `GET /api/orders/page?page=1&size=10` 查看订单；`page` 默认1、`size` 默认10且最多100。
            5. 调用 `POST /api/payments`，请求体示例：`{"orderNo":"ORD...","channel":"MOCK"}`；记录 `paymentNo`。已有 INIT 支付单时会返回同一支付单。
            6. 调用 `GET /api/payments/{paymentNo}` 查询支付单；再调用 `POST /api/payments/{paymentNo}/mock-success` 模拟支付成功。
            7. 再次查询订单与支付单，确认状态分别为 `PAID` 与 `SUCCESS`；重复 mock-success 已是幂等成功。

            **注意：** 所有业务接口都需买家 Bearer Token；订单详情、分页、支付查询与支付操作只允许当前买家本人访问，非本人返回403。
            未登录返回401；参数不合法返回400；不存在返回404（订单5001/支付单5101）；业务冲突返回409；上游依赖不可用返回503。
            下单会按商品域金额生成快照并扣减库存；落单本地失败时只记录 ERROR 告警，不自动回补库存。
            取消订单、真实第三方支付渠道和退款不在本轮范围内，取消接口未开放。
            """;

    /**
     * 注册支付服务文档及默认 Bearer 认证要求。
     *
     * @return OpenAPI 配置
     */
    @Bean
    public OpenAPI payServiceOpenApi() {
        // Swagger 使用 HTTP Bearer 方式发送登录 Token，不需要用户手写 Bearer 前缀。
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .name(TOKEN_HEADER)
                .description("输入登录返回的 Token，不需要手写 Bearer 前缀");
        return new OpenAPI()
                .info(new Info().title(API_TITLE).version(API_VERSION).description(API_DESCRIPTION))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
