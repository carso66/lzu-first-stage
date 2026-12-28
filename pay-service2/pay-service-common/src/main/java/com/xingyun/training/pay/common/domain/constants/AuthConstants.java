package com.xingyun.training.pay.common.domain.constants;

/**
 * <p> @description 支付服务的 HTTP 鉴权常量。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class AuthConstants {

    /** Authorization 请求头中 Bearer 凭证的前缀 */
    public static final String BEARER_PREFIX = "Bearer ";
    /** OpenAPI Bearer 安全方案名称 */
    public static final String OPENAPI_SECURITY_SCHEME_NAME = "bearerAuth";
    /** OpenAPI HTTP Bearer 认证方案 */
    public static final String OPENAPI_BEARER_SCHEME = "bearer";
    /** OpenAPI Bearer 令牌格式 */
    public static final String OPENAPI_BEARER_FORMAT = "JWT";

    private AuthConstants() {
    }
}
