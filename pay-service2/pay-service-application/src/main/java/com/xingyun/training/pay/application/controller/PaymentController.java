package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.PaymentRequestConverter;
import com.xingyun.training.pay.application.converter.PaymentVOConverter;
import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.common.domain.constants.PayApiConstants;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 处理发起支付、支付查询与模拟渠道回调的 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@RestController
@RequiredArgsConstructor
@Tag(name = "支付")
public class PaymentController {

    private final PaymentFacade paymentFacade;

    /** 为待支付订单发起模拟支付。 */
    @Operation(summary = "发起支付")
    @PostMapping(PayApiConstants.PAYMENT_CREATE)
    public ApiResponse<PaymentResponseVO> create(@Valid @RequestBody CreatePaymentRequestVO request) {
        var result = paymentFacade.create(PaymentRequestConverter.INSTANCE.toRequest(request));
        return ResponseUtil.success(PaymentVOConverter.INSTANCE.toVO(result.getData()));
    }

    /** 查询支付单详情。 */
    @Operation(summary = "查询支付单")
    @GetMapping(PayApiConstants.PAYMENT_DETAIL)
    public ApiResponse<PaymentResponseVO> detail(@PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        var result = paymentFacade.detail(paymentNo);
        return ResponseUtil.success(PaymentVOConverter.INSTANCE.toVO(result.getData()));
    }

    /** 在模拟回调启用时处理渠道成功通知。 */
    @Operation(summary = "模拟支付成功", description = "需要显式启用模拟回调")
    @SecurityRequirements
    @PostMapping(PayApiConstants.PAYMENT_MOCK_SUCCESS)
    public ApiResponse<PaymentResponseVO> mockSuccess(
            @PathVariable(PayApiConstants.VAR_PAYMENT_NO) String paymentNo) {
        var result = paymentFacade.mockSuccess(paymentNo);
        return ResponseUtil.success(PaymentVOConverter.INSTANCE.toVO(result.getData()));
    }
}
