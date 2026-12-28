package com.xingyun.training.pay.application.facade.cmd.impl;

import java.util.UUID;

/**
 * <p> @description 生成交易域订单号与支付单号。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
final class TradeNumberGenerator {

    private static final String ORDER_PREFIX = "ORD";
    private static final String PAYMENT_PREFIX = "PAY";

    private TradeNumberGenerator() {
    }

    static String nextOrderNo() {
        return generate(ORDER_PREFIX);
    }

    static String nextPaymentNo() {
        return generate(PAYMENT_PREFIX);
    }

    private static String generate(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "");
    }
}
