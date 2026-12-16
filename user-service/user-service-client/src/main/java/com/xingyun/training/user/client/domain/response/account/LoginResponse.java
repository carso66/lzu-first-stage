package com.xingyun.training.user.client.domain.response.account;

import lombok.Data;

/**
 * <p> @description 登录响应。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Data
public class LoginResponse {
    /** JWT，后续请求放在 Authorization: Bearer 后 */
    private String token;
    /** 账号 id */
    private Long accountId;
    /** 身份 id：普通用户为买家 id，卖家为卖家 id */
    private Long identityId;
    /** BUYER / SELLER */
    private String role;
    /** 账号名称 */
    private String name;
}
