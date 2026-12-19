package com.xingyun.training.user.application.domain.response.seller;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 卖家响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "卖家详情响应")
@Data
public class SellerResponseVO {
    /** 卖家 id */
    @Schema(description = "卖家 ID", example = "1")
    private Long sellerId;
    /** 账号 id */
    @Schema(description = "关联账号 ID", example = "2")
    private Long accountId;
    /** 名称 */
    @Schema(description = "卖家姓名", example = "李四")
    private String name;
    /** 手机号 */
    @Schema(description = "手机号（已脱敏）", example = "138****0002")
    private String phone;
    /** 店铺名 */
    @Schema(description = "店铺名称", example = "兰州优选旗舰店")
    private String shopName;
    /** 状态 */
    @Schema(description = "卖家状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
    /** 有效启用：账号存在且启用、角色为 SELLER、卖家档案存在且启用 */
    @Schema(description = "有效启用状态", example = "true")
    private Boolean effectiveEnabled;
}
