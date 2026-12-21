package com.xingyun.training.user.application.domain.response.seller;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 当前有效卖家的 HTTP 身份响应，不包含个人资料或 Token。 */
@Data
@Schema(description = "当前有效卖家身份；账号与卖家档案均存在且启用")
public class CurrentSellerResponseVO {

    /** 当前登录账号的真实编号，来源于已验证的登录上下文和实时账号查询。 */
    @Schema(description = "账号 ID", example = "10")
    private Long accountId;

    /** 当前账号关联的真实卖家编号，不保证与账号编号相同。 */
    @Schema(description = "卖家 ID（不等同于账号 ID）", example = "200")
    private Long sellerId;
}
