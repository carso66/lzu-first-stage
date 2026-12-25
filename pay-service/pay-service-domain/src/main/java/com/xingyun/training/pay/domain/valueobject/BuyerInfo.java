package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * 用户能力组合返回的信息；不复用 User 服务的 Response 或数据库对象。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Data
public class BuyerInfo {
    /** buyer.id，必须与登录 BUYER 的 userId 匹配。 */
    private Long buyerId;
    /** 关联 account.id，必须与登录 accountId 匹配。 */
    private Long accountId;
    /** 买家姓名。 */
    private String name;
    /** 买家档案实时状态，1启用、0禁用。 */
    private Integer status;
    /** 关联账号实时状态，来自账号详情，1启用、0禁用，不能只看Token。 */
    private Integer accountStatus;
    /** 关联账号角色，来自账号详情，买家必须为 BUYER。 */
    private String accountRole;
}
