package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * <p> @description 买家值对象：跨域返回的只读信息。
 *
 * 来自用户域（D01-A 的 currentBuyer），只读、不缓存；
 * status：1 启用、0 禁用，启用校验在领域服务中做。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class BuyerInfo {
    /** 买家编号。 */
    private Long buyerId;
    /** 关联账号编号。 */
    private Long accountId;
    /** 买家姓名。 */
    private String name;
    /** 1 启用、0 禁用。 */
    private Integer status;
}
