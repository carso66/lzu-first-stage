package com.xingyun.training.pay.common.util;

import java.security.SecureRandom;

/**
 * <p> @description 业务单号生成器：时间戳(毫秒) + 随机数，唯一索引兜底。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class BizNoGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private BizNoGenerator() {
    }

    public static String orderNo() {
        return "O" + System.currentTimeMillis() + String.format("%04d", RANDOM.nextInt(10000));
    }

    public static String paymentNo() {
        return "P" + System.currentTimeMillis() + String.format("%04d", RANDOM.nextInt(10000));
    }
}
