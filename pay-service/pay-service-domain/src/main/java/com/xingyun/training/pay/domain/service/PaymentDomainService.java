package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

/**
 * 支付纯领域规则定义，第9步实现；订单与支付的事务及幂等分支由 Cmd 组织。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public final class PaymentDomainService {

    /** 显式阻止尚未实现的规则进入正常业务。 */
    private static final String NOT_IMPLEMENTED = "第4步领域规则定义，待第9步实现";

    private PaymentDomainService() {
    }

    /**
     * 检查支付号、订单号、正整数分金额和 INIT 初态，非法输入抛 PARAM_ERROR。
     * @param payment 待新增支付单
     */
    public static void validateForCreate(Payment payment) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * INIT 允许成功处理，SUCCESS 允许进入幂等核实，FAILED 或非法状态拒绝。
     * SUCCESS 分支仍需由 Cmd 核实订单为 PAID，不能在此直接宣告整个用例成功。
     * @param payment 当前支付单，非法流转抛 INVALID_STATUS
     */
    public static void assertCanSucceed(Payment payment) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * 核对支付单关联订单号和金额一致，异常组合抛 INVALID_STATUS。
     * @param payment 当前支付单
     * @param orderNo 从订单聚合获得的业务号
     * @param amount 从订单聚合获得的总金额，单位分
     */
    public static void assertMatchesOrder(Payment payment, String orderNo, Long amount) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}
