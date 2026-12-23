package com.xingyun.training.user.client.domain.response.account;

import lombok.Data;

/**
 * <p> @description 登录响应。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class LoginResponse {
    /** JWT，后续请求放在 Authorization: Bearer 后 */
    private String token;
    /** 账号 id */
    private Long accountId;
    /** 当前角色的档案 ID，买家为 buyerId，卖家为 sellerId。 */
    private Long userId;
    /** BUYER / SELLER */
    private String role;
    /** 账号名称 */
    private String name;
}
