package com.xingyun.training.product.common.domain.constants;

/** 认证相关常量（OpenAPI / Swagger 鉴权方案）。 */
public final class AuthConstants {

    /** Authorization 请求头 */
    public static final String TOKEN_HEADER = "Authorization";
    /** OpenAPI Bearer 安全方案名称 */
    public static final String OPENAPI_SECURITY_SCHEME_NAME = "bearerAuth";
    /** OpenAPI HTTP Bearer 认证方案 */
    public static final String OPENAPI_BEARER_SCHEME = "bearer";
    /** OpenAPI Bearer 令牌格式 */
    public static final String OPENAPI_BEARER_FORMAT = "JWT";

    private AuthConstants() {
    }
}
