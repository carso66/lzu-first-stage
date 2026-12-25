package com.xingyun.training.user.client.domain.request.seller;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 修改卖家请求。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Data
public class UpdateSellerRequest {
    /** 卖家姓名，null 表示不修改 */
    private String name;
    /** 手机号，null 表示不修改 */
    @Pattern(regexp = PhoneConstants.PHONE_PATTERN, message = "手机号格式错误")
    private String phone;
    /** 店铺名，null 表示不修改 */
    private String shopName;
}
