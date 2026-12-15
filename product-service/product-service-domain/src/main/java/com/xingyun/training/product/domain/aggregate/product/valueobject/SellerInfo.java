package com.xingyun.training.product.domain.aggregate.product.valueobject;

import lombok.Data;

/**
 * <p> @description 卖家信息值对象：商品聚合在发布校验时使用的「卖家快照」领域视图；
 * <p> 由 UserAbility 跨服务取回，禁止把 user-service 的 SellerResponse / DTO 透传进领域。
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
