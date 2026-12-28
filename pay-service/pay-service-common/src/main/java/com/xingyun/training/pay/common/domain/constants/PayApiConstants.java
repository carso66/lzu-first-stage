package com.xingyun.training.pay.common.domain.constants;

/**
 * 已有七条 HTTP 路径与业务编号长度约束。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public final class PayApiConstants {

    /** 服务注册名称。 */
    public static final String SERVICE_NAME = "pay-service";
    /** 创建订单。 */
    public static final String ORDERS = "/api/orders";
    /** 订单详情。 */
    public static final String ORDER_DETAIL = "/api/orders/{orderNo}";
    /** 当前买家订单分页。 */
    public static final String ORDER_PAGE = "/api/orders/page";
    /** 取消订单，选修。 */
    public static final String ORDER_CANCEL = "/api/orders/{orderNo}/cancel";
    /** 创建支付。 */
    public static final String PAYMENTS = "/api/payments";
    /** 支付详情。 */
    public static final String PAYMENT_DETAIL = "/api/payments/{paymentNo}";
    /** 模拟支付成功。 */
    public static final String PAYMENT_MOCK_SUCCESS = "/api/payments/{paymentNo}/mock-success";
    /** 数据库业务编号长度上限。 */
    public static final int BUSINESS_NO_MAX_LENGTH = 64;

    private PayApiConstants() {
    }
}
