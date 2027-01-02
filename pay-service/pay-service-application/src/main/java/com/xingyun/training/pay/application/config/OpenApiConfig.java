package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.domain.constants.AuthConstants;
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
 * @date : 2026-12-28
 **/
@Configuration
public class OpenApiConfig {

    /** 文档标题 */
    private static final String API_TITLE = "pay-service · 支付域 API";
    /** 文档版本 */
    private static final String API_VERSION = "1.0.0";
    /** 文档说明（含 W3 快速调试指引） */
    private static final String API_DESCRIPTION = "第一阶段训练支付服务接口文档。"
            + "W3 推荐联调顺序：1) 先在 user-service 调用 POST /api/accounts/login 获取 JWT Token；"
            + "2) 点击右上角 Authorize 粘贴 Token（无需手写 Bearer 前缀）；"
            + "3) 调用 POST /api/orders 创建订单；"
            + "4) 调用 POST /api/payments 创建支付，再调用 POST /api/payments/{paymentNo}/mock-success 模拟支付成功（未鉴权返回 401）。";
    /** Bearer 认证说明 */
    private static final String SECURITY_SCHEME_DESCRIPTION = "输入 user-service 登录接口返回的 JWT Token（无需手写 Bearer 前缀）";

    /**
     * 构造 OpenAPI 配置，注册 Bearer JWT 安全方案并作为默认鉴权要求。
     *
     * @return OpenAPI 文档配置对象
     */
    @Bean
    public OpenAPI payServiceOpenApi() {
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
