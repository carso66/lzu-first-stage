package com.xingyun.training.user.client.domain.response.seller;

import lombok.Data;

/**
 * 当前有效卖家的最小身份响应，仅由实时身份校验成功的用例返回。
 * 账号编号和卖家编号属于不同聚合，不保证相等；不携带密码、手机号或店铺资料。
 */
@Data
public class CurrentSellerResponse {

    /** 已验证登录账号对应的真实账号编号。 */
    private Long accountId;

    /** 按账号关联查询得到的真实卖家编号，不能用 Token 的 userId 替代。 */
    private Long sellerId;
}
