package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.PaymentRequestConverter;
import com.xingyun.training.pay.application.converter.PaymentVOConverter;
import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 支付 HTTP 入口：@Valid 校验 + VO↔Request/Response 转换，零业务逻辑。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Tag(name = "支付接口", description = "发起支付、查询支付详情与模拟支付成功")
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentFacade paymentFacade;

    public PaymentController(PaymentFacade paymentFacade) {
        this.paymentFacade = paymentFacade;
    }

    /** 创建支付。 */
    @Operation(summary = "创建支付", description = "需携带 Bearer Token，按订单号创建支付单（重复发起幂等复用）")
    @PostMapping
    public ApiResponse<PaymentResponseVO> create(@Valid @RequestBody CreatePaymentRequestVO vo) {
        PaymentResponse response = paymentFacade.create(PaymentRequestConverter.INSTANCE.toRequest(vo)).getData();
        return ApiResponse.success(PaymentVOConverter.INSTANCE.toVO(response));
    }

    /** 按支付单号查询详情。 */
    @Operation(summary = "查询支付详情", description = "需携带 Bearer Token，按支付单号查询支付详情")
    @GetMapping("/{paymentNo}")
    public ApiResponse<PaymentResponseVO> detail(
            @Parameter(description = "支付单号", example = "P1700000000000001")
            @PathVariable("paymentNo") String paymentNo) {
        return ApiResponse.success(PaymentVOConverter.INSTANCE.toVO(paymentFacade.detail(paymentNo).getData()));
    }

    /** 模拟支付成功。 */
    @Operation(summary = "模拟支付成功", description = "需携带 Bearer Token，将支付单状态置为 SUCCESS（仅联调演示用）")
    @PostMapping("/{paymentNo}/mock-success")
    public ApiResponse<PaymentResponseVO> mockSuccess(
            @Parameter(description = "支付单号", example = "P1700000000000001")
            @PathVariable("paymentNo") String paymentNo) {
        return ApiResponse.success(PaymentVOConverter.INSTANCE.toVO(paymentFacade.mockSuccess(paymentNo).getData()));
    }
}
