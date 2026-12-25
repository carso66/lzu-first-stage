package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;

/**
 * 支付单复用和成功回调的状态规则。
 * <p>W3 本轮第 9 步实现第 4 步的定义。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public final class PaymentDomainService {

    private PaymentDomainService() {
    }

    /**
     * 检查已有支付单是否仍是 {@code INIT}。
     * <p>买家再次发起支付时，只有初始化支付单能沿用原单号。首次成功回调也复用这个校验，
     * 避免两个入口对「初始化」的判断不一致。
     *
     * @param payment 待检查的支付单
     * @throws BizException 支付单未处于初始化状态时，错误码为 {@code INVALID_STATUS}
     */
    public static void requireInitial(Payment payment) {
        if (payment == null || payment.getStatus() != PaymentStatus.INIT) {
            throw new BizException(ErrorCode.INVALID_STATUS);
        }
    }

    /**
     * 重点方法：判断收到成功回调后，是否还需要尝试写库。
     *
     * <ul>
     *   <li>{@code SUCCESS}：前一次已成功，返回 {@code false}，调用方直接返回已有结果。</li>
     *   <li>{@code INIT}：允许尝试首次写入，返回 {@code true}。调用方仍需核对订单状态，
     *       并检查数据库条件更新的影响行数。</li>
     *   <li>{@code FAILED} 或状态无效：抛出 {@code INVALID_STATUS}，保持原有数据。</li>
     * </ul>
     *
     * <p>这里只判断回调分支，订单与支付单的写入由后续 Cmd 在同一事务内编排。
     *
     * @param payment 收到成功回调的支付单
     * @return {@code INIT} 返回 {@code true}，{@code SUCCESS} 返回 {@code false} 供幂等处理
     * @throws BizException 支付单既非初始化也非成功时，错误码为 {@code INVALID_STATUS}
     */
    public static boolean needsSuccessUpdate(Payment payment) {
        if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS) {
            return false;
        }
        requireInitial(payment);
        return true;
    }
}
