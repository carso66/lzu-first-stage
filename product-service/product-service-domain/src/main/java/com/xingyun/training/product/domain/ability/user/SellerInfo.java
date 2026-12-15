package com.xingyun.training.product.domain.ability.user;

import lombok.Data;

/**
 * <p> @description 卖家信息值对象（防腐层返回物）：只保留商品域判断所需的最小字段，
 * <p> 禁止把 user-service 的 SellerResponse / DTO 直接透传进领域。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class SellerInfo {

    /** 卖家 id */
    private Long sellerId;
    /** 关联账号 id */
    private Long accountId;
    /** 卖家状态码：1 启用 / 0 禁用 */
    private Integer status;
}
