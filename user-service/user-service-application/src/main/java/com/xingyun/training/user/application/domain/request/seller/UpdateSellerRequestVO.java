package com.xingyun.training.user.application.domain.request.seller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * <p> @description 修改卖家请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "修改卖家资料请求（仅传入需要修改的字段）")
@Data
public class UpdateSellerRequestVO {
    /** 名称 */
    @Schema(description = "卖家姓名", example = "李四（已修改）")
    @Size(max = 64)
    private String name;
    /** 手机号 */
    @Schema(description = "手机号", example = "13800000022")
    @Size(max = 32)
    private String phone;
    /** 店铺名 */
    @Schema(description = "店铺名称", example = "兰州精选旗舰店")
    @Size(max = 128)
    private String shopName;
}
