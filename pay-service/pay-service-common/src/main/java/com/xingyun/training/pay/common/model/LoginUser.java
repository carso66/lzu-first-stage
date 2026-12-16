package com.xingyun.training.pay.common.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data @NoArgsConstructor @AllArgsConstructor
public class LoginUser {
    private Long accountId;
    /** 身份 id：role=SELLER 时为卖家 id，role=BUYER 时为买家 id */
    private Long identityId;
    private String role;
    private String name;
}
