package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.converter.PaymentConverter;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentChannelEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * <p> @description 编排模拟支付建单、初始化单复用和成功回调。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
public class PaymentCmdFacadeImpl implements PaymentCmdFacade {

    private static final String PAYMENT_ORDER_INDEX = "uk_payment_order";
    private static final Pattern ORDER_INDEX_VIOLATION = Pattern.compile(
            "(?i)(?:for key ['`](?:[\\w]+\\.)?" + PAYMENT_ORDER_INDEX + "['`]"
                    + "|violation:\\s*\"(?:[\\w]+\\.)?" + PAYMENT_ORDER_INDEX + "(?:_index_[\\w]+)?\\s+ON\\s)");

    private final OrderDomainFacade orderDomainFacade;
    private final PaymentDomainFacade paymentDomainFacade;
    private final TransactionTemplate paymentTransaction;

    /** 注入领域门面，并为建单和冲突后的加锁重读配置独立事务。 */
    public PaymentCmdFacadeImpl(OrderDomainFacade orderDomainFacade, PaymentDomainFacade paymentDomainFacade,
                                PlatformTransactionManager transactionManager) {
        this.orderDomainFacade = orderDomainFacade;
        this.paymentDomainFacade = paymentDomainFacade;
        this.paymentTransaction = new TransactionTemplate(transactionManager);
        this.paymentTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 锁定当前买家的订单，并创建或复用初始化支付单。 */
    @Override
    public PaymentResponse create(CreatePaymentRequest request) {
        Long accountId = UserContextHolder.requireBuyer().getAccountId();
        if (request == null || request.getOrderNo() == null || request.getOrderNo().isBlank()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        PaymentChannelEnum.from(request.getChannel());
        String orderNo = request.getOrderNo();

        Payment payment;
        try {
            payment = paymentTransaction.execute(status -> createOrReuse(orderNo, accountId));
        } catch (DuplicateKeyException failure) {
            if (!isOrderUniqueConflict(failure)) {
                throw new BizException(PayServiceErrorCode.CONFLICT);
            }
            payment = paymentTransaction.execute(status -> reuseAfterConflict(orderNo, accountId));
        }
        return PaymentConverter.INSTANCE.toResponse(payment);
    }

    /** 模拟支付成功时先锁订单，再重读和更新支付单。 */
    @Override
    @Transactional
    public PaymentResponse mockSuccess(String paymentNo) {
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        String orderNo = paymentDomainFacade.getByPaymentNo(paymentNo).getPaymentInfo().getOrderNo();
        Order order = orderDomainFacade.lockByOrderNo(orderNo);
        Payment payment = paymentDomainFacade.lockByPaymentNoAndOrderNo(paymentNo, orderNo);

        if (payment.getPaymentInfo().getStatus() != PaymentStatusEnum.SUCCESS) {
            OrderDomainService.assertCreated(order);
            PaymentDomainService.assertReusable(payment);
            paymentDomainFacade.markSuccess(payment);
            orderDomainFacade.markPaid(order);
        }
        return PaymentConverter.INSTANCE.toResponse(payment);
    }

    private Payment createOrReuse(String orderNo, Long accountId) {
        Order order = lockPayableOrder(orderNo, accountId);
        Optional<Payment> existing = paymentDomainFacade.findByOrderNoForUpdate(orderNo);
        if (existing.isPresent()) {
            return requireReusable(existing.get());
        }
        return paymentDomainFacade.save(PaymentDomainService.create(TradeNumberGenerator.nextPaymentNo(), order));
    }

    private Payment reuseAfterConflict(String orderNo, Long accountId) {
        lockPayableOrder(orderNo, accountId);
        return requireReusable(paymentDomainFacade.findByOrderNoForUpdate(orderNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.CONFLICT)));
    }

    private Order lockPayableOrder(String orderNo, Long accountId) {
        Order order = orderDomainFacade.lockByOrderNoAndAccountId(orderNo, accountId);
        OrderDomainService.assertPayable(order);
        return order;
    }

    private Payment requireReusable(Payment payment) {
        PaymentDomainService.assertReusable(payment);
        return payment;
    }

    private boolean isOrderUniqueConflict(DuplicateKeyException failure) {
        Throwable cause = failure.getMostSpecificCause();
        return cause instanceof SQLException sqlException && sqlException.getMessage() != null
                && ORDER_INDEX_VIOLATION.matcher(sqlException.getMessage()).find();
    }
}
