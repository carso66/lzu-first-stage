package com.xingyun.training.pay.application.controller;

import com.xingyun.training.pay.application.converter.PaymentRequestConverter;
import com.xingyun.training.pay.application.converter.PaymentVOConverter;
import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.facade.PaymentFacade;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ApiResponse;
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
 * 支付 HTTP 入口：只负责路由、请求校验和 VO 转换，支付状态流转与事务由 {@link PaymentFacade} 委托用例完成。
 */
@Tag(name = "支付接口", description = "发起支付、查询支付单与模拟支付成功")
@RestController
@RequestMapping(PaymentController.BASE_PATH)
public class PaymentController {

    /** 支付接口统一前缀。 */
    public static final String BASE_PATH = "/api/payments";
    /** 支付单详情路径。 */
    private static final String DETAIL_PATH = "/{paymentNo}";
    /** mock 支付成功路径。 */
    private static final String MOCK_SUCCESS_PATH = "/{paymentNo}/mock-success";

    private final PaymentFacade paymentFacade;

    /** 只注入对外门面接口，不直接访问 Cmd/Query 或领域服务。 */
    public PaymentController(PaymentFacade paymentFacade) {
        this.paymentFacade = paymentFacade;
    }

    /**
     * 发起支付：校验 orderNo 后转 client DTO，复用 INIT 或按需要新建支付单。
     *
     * @param vo 发起支付请求 VO
     * @return 门面原始信封，data 转为支付单 VO
     */
    @Operation(summary = "发起支付",
            description = "需买家 Bearer Token。orderNo 必填且只能为自己的订单发起支付；channel 为兼容字段，"
                    + "接受任意值但不落库、不影响行为。已有 INIT 支付单则复用同一 paymentNo；"
                    + "未登录401；参数不合法400；非本人403；订单不存在404（业务码5001）；"
                    + "订单非 CREATED 或已有非 INIT 支付单409（业务码5104/5103）；依赖不可用503。")
    @PostMapping
    public ApiResponse<PaymentResponseVO> create(@Valid @RequestBody CreatePaymentRequestVO vo) {
        ApiResponse<PaymentResponse> response = paymentFacade.create(
                PaymentRequestConverter.INSTANCE.toRequest(vo));
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                PaymentVOConverter.INSTANCE.toVO(response.getData()));
    }

    /**
     * 查询支付单：归属校验由用例在返回任何状态前完成。
     *
     * @param paymentNo 支付单号
     * @return 门面原始信封，data 转为支付单 VO
     */
    @Operation(summary = "查询支付单",
            description = "需买家 Bearer Token，仅支付单所属订单的买家可查。未登录401；非本人403；"
                    + "支付单不存在404（业务码5101）；支付单关联订单缺失500；依赖不可用503。")
    @GetMapping(DETAIL_PATH)
    public ApiResponse<PaymentResponseVO> detail(
            @Parameter(description = "支付单号") @PathVariable("paymentNo") String paymentNo) {
        ApiResponse<PaymentResponse> response = paymentFacade.detail(paymentNo);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                PaymentVOConverter.INSTANCE.toVO(response.getData()));
    }

    /**
     * mock 支付成功：无请求体，重复调用已 SUCCESS 时幂等返回。
     *
     * @param paymentNo 支付单号
     * @return 门面原始信封，data 为 SUCCESS 支付单 VO
     */
    @Operation(summary = "模拟支付成功",
            description = "需买家 Bearer Token，且为支付单所属订单的买家。无请求体。INIT 支付单与所属 CREATED 订单"
                    + "在同一事务内改为 SUCCESS/PAID；已 SUCCESS 幂等返回200；FAILED 或订单非 CREATED "
                    + "返回409（业务码5104）且不改状态。未登录401；非本人403；支付单不存在404（业务码5101）。")
    @PostMapping(MOCK_SUCCESS_PATH)
    public ApiResponse<PaymentResponseVO> mockSuccess(
            @Parameter(description = "支付单号") @PathVariable("paymentNo") String paymentNo) {
        ApiResponse<PaymentResponse> response = paymentFacade.mockSuccess(paymentNo);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                PaymentVOConverter.INSTANCE.toVO(response.getData()));
    }
}
