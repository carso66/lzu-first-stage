package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * 用户域返回的买家信息快照。
 * <p>W3 本轮第 6 步明确账号 ID、买家 ID 和状态的来源。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
@Data
public class BuyerInfo {
    /** W3 本轮第 8 步新增，用户域确认的买家启用状态。 */
    public static final int ENABLED = 1;

    /** 用户域确认的买家禁用状态。 */
    public static final int DISABLED = 0;

    /** 买家档案 ID。 */
    private Long buyerId;
    /** 买家关联的账号 ID。 */
    private Long accountId;
    /** 买家姓名。 */
    private String name;
    /** 买家状态，1 表示启用，0 表示禁用。 */
    private Integer status;
}
