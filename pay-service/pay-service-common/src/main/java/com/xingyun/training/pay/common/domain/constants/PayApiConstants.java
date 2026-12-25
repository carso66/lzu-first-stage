package com.xingyun.training.pay.common.domain.constants;

// W3 本轮第 2 步新增。集中声明订单和支付 Facade 沿用的 HTTP 路径。
// @author 唐荣君
// @date 2026-12-25
public final class PayApiConstants {

    // 订单号路径变量
    public static final String VAR_ORDER_NO = "orderNo";
    // 支付单号路径变量
    public static final String VAR_PAYMENT_NO = "paymentNo";

    // 下单路径
    public static final String ORDER_BASE = "/api/orders";
    // 订单详情路径
    public static final String ORDER_DETAIL = ORDER_BASE + "/{" + VAR_ORDER_NO + "}";
    // 订单分页路径
    public static final String ORDER_PAGE = ORDER_BASE + "/page";
    // 取消订单的选修契约路径
    public static final String ORDER_CANCEL = ORDER_DETAIL + "/cancel";

    // 发起支付路径
    public static final String PAYMENT_BASE = "/api/payments";
    // 支付详情路径
    public static final String PAYMENT_DETAIL = PAYMENT_BASE + "/{" + VAR_PAYMENT_NO + "}";
    // 模拟支付成功回调路径
    public static final String PAYMENT_MOCK_SUCCESS = PAYMENT_DETAIL + "/mock-success";

    private PayApiConstants() {
    }
}
