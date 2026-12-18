package com.xingyun.training.user.client.domain.response.seller;

import lombok.Data;

/**
 * <p> @description 卖家响应。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Data
public class SellerResponse {
    /** 卖家 id */
    private Long sellerId;
    /** 关联账号 id */
    private Long accountId;
    /** 卖家姓名 */
    private String name;
    /** 手机号（脱敏） */
    private String phone;
    /** 店铺名 */
    private String shopName;
    /** 1 启用，0 禁用 */
    private Integer status;
    /** 创建时间 */
    private Long createdAt;
}
