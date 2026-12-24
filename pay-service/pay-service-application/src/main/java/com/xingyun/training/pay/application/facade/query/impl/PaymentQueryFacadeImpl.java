package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.application.facade.support.FacadeResponseMapper;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 支付单读用例编排实现。
 *
 * <p>支付单存在但其关联订单缺失时视为数据关系损坏：记录 ERROR 并对外返回 500，
 * 不把订单 404 透传出去，也不在响应中泄露支付单状态。
 */
@Service
public class PaymentQueryFacadeImpl implements PaymentQueryFacade {

    private static final Logger log = LoggerFactory.getLogger(PaymentQueryFacadeImpl.class);

    private final UserAbilityProvider userAbilityProvider;
    private final PaymentDomainFacade paymentDomainFacade;
    private final OrderDomainFacade orderDomainFacade;

    /** 构造注入用户能力与订单/支付领域门面。 */
    public PaymentQueryFacadeImpl(UserAbilityProvider userAbilityProvider,
                                  PaymentDomainFacade paymentDomainFacade,
                                  OrderDomainFacade orderDomainFacade) {
        this.userAbilityProvider = userAbilityProvider;
        this.paymentDomainFacade = paymentDomainFacade;
        this.orderDomainFacade = orderDomainFacade;
    }

    /** 查询详情：身份 → 支付单（缺失5101）→ 所属订单（缺失按损坏500）→ 归属 → 映射。 */
    @Override
    public PaymentResponse detail(String paymentNo) {
        Long buyerId = userAbilityProvider.getDefault().currentBuyer().getBuyerId();
        Payment payment = paymentDomainFacade.getByPaymentNo(paymentNo);

        Order order;
        try {
            // 按 §7.4：通过领域门面的 getByOrderNo 取订单，只在“关联订单不存在”时转换为数据损坏错误。
            order = orderDomainFacade.getByOrderNo(payment.getOrderNo());
        } catch (BizException e) {
            if (e.getCode() != ErrorCode.ORDER_NOT_FOUND.getCode()) {
                // 其余业务/仓储异常原样上抛，不能一并伪装成关联订单缺失。
                throw e;
            }
            // 只记录支付单号、订单号与“关系损坏”事实，不输出支付状态等可能敏感的业务信息。
            log.error("支付单查询发现数据关系损坏，关联订单不存在：paymentNo={}, orderNo={}",
                    paymentNo, payment.getOrderNo());
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        OrderDomainService.assertOwner(order, buyerId);
        return FacadeResponseMapper.toPaymentResponse(payment);
    }
}
