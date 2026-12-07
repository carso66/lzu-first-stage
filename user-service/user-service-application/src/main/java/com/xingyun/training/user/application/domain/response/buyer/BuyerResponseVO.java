package com.xingyun.training.user.application.domain.response.buyer;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 买家响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "买家详情响应")
@Data
public class BuyerResponseVO {
    /** 买家 id */
    @Schema(description = "买家 ID", example = "1")
    private Long buyerId;
    /** 账号 id */
    @Schema(description = "关联账号 ID", example = "1")
    private Long accountId;
    /** 名称 */
    @Schema(description = "买家姓名", example = "张三")
    private String name;
    /** 手机号 */
    @Schema(description = "手机号（已脱敏）", example = "138****0001")
    private String phone;
    /** 状态 */
    @Schema(description = "买家状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
    /** 合作状态 */
    @Schema(description = "合作状态（1 合作中 / 2 终止）", example = "1")
    private Integer cooperationStatus;
}
