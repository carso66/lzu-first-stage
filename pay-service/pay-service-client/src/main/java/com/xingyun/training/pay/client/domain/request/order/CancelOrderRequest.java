package com.xingyun.training.pay.client.domain.request.order;

import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订单定位请求；业务编号来自原有路径参数，身份来自登录上下文。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class CancelOrderRequest {

    /** 要查询或操作的业务订单号。 */
    @NotBlank(message = "订单号不能为空")
    @Size(max = PayApiConstants.BUSINESS_NO_MAX_LENGTH, message = "订单号过长")
    private String orderNo;
}
