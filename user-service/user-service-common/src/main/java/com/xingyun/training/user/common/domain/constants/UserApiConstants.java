package com.xingyun.training.user.common.domain.constants;

/**
 * <p> @description 用户服务 HTTP 路径常量，避免 Controller/Facade 中重复写字符串。
 *
 * @author : 训练项目组
 * @date : 2026-11-30
 **/
public final class UserApiConstants {

    /** API 路径通配符（拦截器拦截范围） */
    public static final String API_PATH_PATTERN = "/api/**";
    /** 内部业务接口同样校验登录 Token，不因路径包含 internal 就默认可信。 */
    public static final String INTERNAL_PATH_PATTERN = "/internal/**";
    /** 账号基础路径 */
    public static final String ACCOUNT_BASE = "/api/accounts";
    /** 买家基础路径 */
    public static final String BUYER_BASE = "/api/buyers";
    /** 卖家基础路径 */
    public static final String SELLER_BASE = "/api/sellers";

    /** 相对路径：创建 */
    public static final String PATH_CREATE = "/create";
    /** 相对路径：注册 */
    public static final String PATH_REGISTER = "/register";
    /** 相对路径：登录 */
    public static final String PATH_LOGIN = "/login";
    /** 相对路径：分页 */
    public static final String PATH_PAGE = "/page";
    /** 相对路径：账号详情 */
    public static final String PATH_ACCOUNT_DETAIL = "/{accountId}";
    /** 相对路径：账号状态 */
    public static final String PATH_ACCOUNT_STATUS = "/{accountId}/status";
    /** 相对路径：账号密码 */
    public static final String PATH_ACCOUNT_PASSWORD = "/{accountId}/password";
    /** 相对路径：短信验证码 */
    public static final String PATH_ACCOUNT_SMS_CODE = "/sms-code";
    /** 相对路径：买家详情 */
    public static final String PATH_BUYER_DETAIL = "/{buyerId}";
    /** 相对路径：买家状态 */
    public static final String PATH_BUYER_STATUS = "/{buyerId}/status";
    /** 相对路径：卖家详情 */
    public static final String PATH_SELLER_DETAIL = "/{sellerId}";
    /** 相对路径：卖家状态 */
    public static final String PATH_SELLER_STATUS = "/{sellerId}/status";
    /** 路径变量：账号 id */
    public static final String VAR_ACCOUNT_ID = "accountId";
    /** 路径变量：买家 id */
    public static final String VAR_BUYER_ID = "buyerId";
    /** 路径变量：卖家 id */
    public static final String VAR_SELLER_ID = "sellerId";

    /** 创建账号 */
    public static final String ACCOUNT_CREATE = ACCOUNT_BASE + "/create";
    /** 登录 */
    public static final String ACCOUNT_LOGIN = ACCOUNT_BASE + "/login";
    /** 账号详情 */
    public static final String ACCOUNT_DETAIL = ACCOUNT_BASE + "/{accountId}";
    /** 账号分页 */
    public static final String ACCOUNT_PAGE = ACCOUNT_BASE + "/page";
    /** 账号状态 */
    public static final String ACCOUNT_STATUS = ACCOUNT_BASE + "/{accountId}/status";
    /** 账号密码 */
    public static final String ACCOUNT_PASSWORD = ACCOUNT_BASE + "/{accountId}/password";
    /** 短信验证码 */
    public static final String ACCOUNT_SMS_CODE = ACCOUNT_BASE + "/sms-code";

    /** 买家注册 */
    public static final String BUYER_REGISTER = BUYER_BASE + "/register";
    /** 买家详情 */
    public static final String BUYER_DETAIL = BUYER_BASE + "/{buyerId}";
    /** 买家分页 */
    public static final String BUYER_PAGE = BUYER_BASE + "/page";
    /** 买家状态 */
    public static final String BUYER_STATUS = BUYER_BASE + "/{buyerId}/status";

    /** 卖家注册 */
    public static final String SELLER_REGISTER = SELLER_BASE + "/register";
    /** 卖家详情 */
    public static final String SELLER_DETAIL = SELLER_BASE + "/{sellerId}";
    /** 卖家分页 */
    public static final String SELLER_PAGE = SELLER_BASE + "/page";
    /** 卖家状态 */
    public static final String SELLER_STATUS = SELLER_BASE + "/{sellerId}/status";
    /** 当前有效卖家身份，HTTP 入口纳入内部业务接口的 Token 鉴权。 */
    public static final String SELLER_CURRENT = "/internal/sellers/current";
    /** 当前有效买家身份，供支付域获取下单买家信息；同样校验登录 Token。 */
    public static final String BUYER_CURRENT = "/internal/buyers/current";

    private UserApiConstants() {
    }
}
