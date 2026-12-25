package com.xingyun.training.pay.common.domain.constants;

/**
 * <p> @description 支付服务对外路由和路径变量。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class PayApiConstants {

    /** 需要鉴权的业务路由 */
    public static final String AUTHENTICATED_PATH_PATTERN = "/api/**";

    /** 订单号路径变量 */
    public static final String VAR_ORDER_NO = "orderNo";
    /** 支付单号路径变量 */
    public static final String VAR_PAYMENT_NO = "paymentNo";

    /** 下单路径 */
    public static final String ORDER_CREATE = "/api/orders";
    /** 订单详情路径 */
    public static final String ORDER_DETAIL = ORDER_CREATE + "/{" + VAR_ORDER_NO + "}";
    /** 订单分页路径 */
    public static final String ORDER_PAGE = ORDER_CREATE + "/page";
    /** 取消订单路径 */
    public static final String ORDER_CANCEL = ORDER_DETAIL + "/cancel";

    /** 发起支付路径 */
    public static final String PAYMENT_CREATE = "/api/payments";
    /** 支付查询路径 */
    public static final String PAYMENT_DETAIL = PAYMENT_CREATE + "/{" + VAR_PAYMENT_NO + "}";
    /** 模拟支付成功路径 */
    public static final String PAYMENT_MOCK_SUCCESS = PAYMENT_DETAIL + "/mock-success";

    private PayApiConstants() {
    }
}
