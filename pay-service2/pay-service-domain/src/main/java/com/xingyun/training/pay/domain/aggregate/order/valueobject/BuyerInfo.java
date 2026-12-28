package com.xingyun.training.pay.domain.aggregate.order.valueobject;

import lombok.Data;

/**
 * <p> @description 支付域的买家只读信息，由用户服务适配层转换。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class BuyerInfo {

    /** 真实买家 ID */
    private Long buyerId;
    /** 关联登录账号 ID */
    private Long accountId;
    /** 买家名称 */
    private String name;
    /** 账号启用状态 */
    private Integer accountStatus;
    /** 买家启用状态 */
    private Integer status;
}
