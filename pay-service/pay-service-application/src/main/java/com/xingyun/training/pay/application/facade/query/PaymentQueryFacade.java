package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.PaymentResponse;

/** 支付单读用例的应用层编排入口（同进程调用，不是 HTTP/Feign 契约）。 */
public interface PaymentQueryFacade {

    /**
     * 查询支付单详情。先解析当前买家，再查支付单（不存在返回 PAYMENT_NOT_FOUND 5101）
     * 及其所属订单并校验归属（非本人 FORBIDDEN 403）；订单缺失按数据损坏记录 ERROR、
     * 返回 INTERNAL_ERROR 500，且不泄露支付单状态。详见 §7.4、§14.4。
     */
    PaymentResponse detail(String paymentNo);
}
