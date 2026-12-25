package com.xingyun.training.pay.client.facade;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p> @description 支付对外 Facade：发起支付/查询/mock 成功。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "pay-service", contextId = "paymentFacade")
public interface PaymentFacade {

    // W3 本轮第 2 步将原有接口的路径和路径变量名改为引用常量。
    // 对当前买家的待支付订单发起模拟支付，创建或复用初始化支付单。
    @PostMapping(PayApiConstants.PAYMENT_BASE)
    ApiResponse<PaymentResponse> create(@RequestBody CreatePaymentRequest request);

    // 查询当前买家的支付单及最新状态。
    @GetMapping(PayApiConstants.PAYMENT_DETAIL)
    ApiResponse<PaymentResponse> detail(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo);

    // 仅凭路径中的支付单号触发模拟成功回调并返回该支付单。
    @PostMapping(PayApiConstants.PAYMENT_MOCK_SUCCESS)
    ApiResponse<PaymentResponse> mockSuccess(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo);
}
