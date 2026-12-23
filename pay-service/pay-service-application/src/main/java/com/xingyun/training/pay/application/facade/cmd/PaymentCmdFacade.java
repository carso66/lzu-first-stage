package com.xingyun.training.pay.application.facade.cmd;

import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;

/** 支付写用例的应用层编排入口（同进程调用，不是 HTTP/Feign 契约）。 */
public interface PaymentCmdFacade {

    /**
     * 发起支付，返回 INIT 支付单；channel 不落库、不影响行为。
     * 先校验当前买家、订单归属和状态；已有 INIT 复用，已有非 INIT 返回 DUPLICATE_PAY，
     * 否则新建（金额取订单总额）。唯一键冲突时重查，仍无记录则记录 ERROR 并抛 CONFLICT(409)。
     * 其他错误码与细节见 §7.2。
     */
    PaymentResponse create(CreatePaymentRequest request);

    /**
     * mock 支付成功（演示用）：INIT 支付单置为 SUCCESS，所属订单置为 PAID。
     * 同一本地事务内加行锁当前读，校验归属（非本人 403）；支付单已 SUCCESS 则幂等返回，
     * FAILED 或订单非 CREATED 返回 INVALID_STATUS；任一条件更新行数不为 1 时整体回滚。
     * 支付单/订单不存在分别按 5101/500 处理，详见 §7.3。
     */
    PaymentResponse mockSuccess(String paymentNo);
}
