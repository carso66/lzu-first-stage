package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.support.FacadeResponseMapper;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * 支付写用例编排实现。
 *
 * <p>创建支付单依赖“查询复用 + 唯一索引兜底 + 重查”：本类不开启事务，
 * 插入由 {@link PaymentDomainFacade#save(Payment)} 的独立事务提交或回滚，冲突后才能安全重查。
 * mock-success 的两表条件更新则必须处于本类的同一个本地事务中。
 */
@Service
public class PaymentCmdFacadeImpl implements PaymentCmdFacade {

    private static final Logger log = LoggerFactory.getLogger(PaymentCmdFacadeImpl.class);
    /** 支付单号业务前缀，后接 32 位无横线 UUID。 */
    private static final String PAYMENT_NO_PREFIX = "PAY";

    private final UserAbilityProvider userAbilityProvider;
    private final PaymentDomainFacade paymentDomainFacade;
    private final OrderDomainFacade orderDomainFacade;

    /** 构造注入用户能力与订单/支付领域门面；不直接访问 Repository、Feign 或商品域。 */
    public PaymentCmdFacadeImpl(UserAbilityProvider userAbilityProvider,
                                PaymentDomainFacade paymentDomainFacade,
                                OrderDomainFacade orderDomainFacade) {
        this.userAbilityProvider = userAbilityProvider;
        this.paymentDomainFacade = paymentDomainFacade;
        this.orderDomainFacade = orderDomainFacade;
    }

    /**
     * 创建支付单：不标事务注解。已有 INIT 复用，非 INIT 报重复支付；
     * 插入命中唯一键时从事务代理的异常后重查，防止并发下生成第二条支付单。
     */
    @Override
    public PaymentResponse create(CreatePaymentRequest request) {
        // 与 CreatePaymentRequest 的 @NotBlank 等价，非法请求不触发用户/订单远程查询。
        if (request == null || request.getOrderNo() == null || request.getOrderNo().isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "订单号不能为空");
        }
        String orderNo = request.getOrderNo();
        Long buyerId = userAbilityProvider.getDefault().currentBuyer().getBuyerId();
        Order order = orderDomainFacade.getByOrderNo(orderNo);
        // D03-A：归属校验先于订单状态与支付单查询，不能向非本人泄露订单/支付状态。
        OrderDomainService.assertOwner(order, buyerId);
        OrderDomainService.assertCanPay(order);

        Optional<Payment> existing = paymentDomainFacade.findByOrderNo(orderNo);
        if (existing.isPresent()) {
            return reuseIfInitOrReject(existing.get());
        }

        Payment payment = PaymentDomainService.createPayment(newPaymentNo(), order);
        try {
            return FacadeResponseMapper.toPaymentResponse(paymentDomainFacade.save(payment));
        } catch (DuplicateKeyException exception) {
            return resolveAfterDuplicateKey(orderNo, exception);
        }
    }

    /**
     * mock 支付成功：同一事务内先锁支付单，再校验订单关系/归属/状态，
     * 支付条件更新和订单条件更新任一影响行数不为 1 都抛异常触发整单回滚。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentResponse mockSuccess(String paymentNo) {
        // 步骤顺序按 §7.3：身份 → 行锁 → 订单存在性 → 归属 → 幂等/状态 → 两次条件更新。
        Long buyerId = userAbilityProvider.getDefault().currentBuyer().getBuyerId();
        Payment payment = paymentDomainFacade.getByPaymentNoForUpdate(paymentNo);

        Order order = orderDomainFacade.findByOrderNo(payment.getOrderNo()).orElseThrow(() -> {
            log.error("mock-success 支付单关联订单不存在，数据关系损坏：paymentNo={}, orderNo={}",
                    paymentNo, payment.getOrderNo());
            return new BizException(ErrorCode.INTERNAL_ERROR);
        });
        // 必须在返回 SUCCESS 幂等结果或任何更新之前校验归属。
        OrderDomainService.assertOwner(order, buyerId);
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            // 先判 SUCCESS 再判订单状态：先成功后重试即使订单已 PAID 也应 200 幂等返回。
            return FacadeResponseMapper.toPaymentResponse(payment);
        }
        // 到这里支付只可能是 INIT 或 FAILED；FAILED 会由领域守卫抛 5104，INIT 才继续。
        PaymentDomainService.assertCanMockSuccess(payment);
        // 订单非 CREATED 时在任何写操作前拒绝，支付单保持 INIT。
        OrderDomainService.assertCanMarkPaid(order);

        if (!paymentDomainFacade.markSuccessIfInit(paymentNo)) {
            // 抛异常让 @Transactional 回滚；即使后续订单更新失败，支付单更新也会一起撤销。
            throw new BizException(ErrorCode.INVALID_STATUS, "支付单状态已变化，无法标记为成功");
        }
        if (!orderDomainFacade.markPaidIfCreated(order.getOrderNo())) {
            // 订单条件更新失败表示状态已被并发修改，整个事务回滚，支付单不能停在 SUCCESS。
            throw new BizException(ErrorCode.INVALID_STATUS, "订单状态已变化，无法标记为已支付");
        }

        // 数据库已更新成功，将本次读取的领域对象状态同步为最终结果再映射响应。
        payment.setStatus(PaymentStatus.SUCCESS);
        return FacadeResponseMapper.toPaymentResponse(payment);
    }

    /** 已有支付单：INIT 原样复用；其他状态按 D06 方案1返回重复支付 5103。 */
    private PaymentResponse reuseIfInitOrReject(Payment payment) {
        if (payment.getStatus() == PaymentStatus.INIT) {
            return FacadeResponseMapper.toPaymentResponse(payment);
        }
        throw new BizException(ErrorCode.DUPLICATE_PAY);
    }

    /**
     * 唯一索引冲突后的唯一收口：重新查询。
     * 查到 INIT 则复用；查到非 INIT 时重读最新订单，用领域守卫按 D06 区分 5104/5103；
     * 仍查不到任何支付单记录则记录 ERROR 并返回 CONFLICT，绝不静默。
     */
    private PaymentResponse resolveAfterDuplicateKey(String orderNo, DuplicateKeyException exception) {
        Optional<Payment> latestPayment = paymentDomainFacade.findByOrderNo(orderNo);
        if (latestPayment.isPresent()) {
            Payment payment = latestPayment.get();
            if (payment.getStatus() == PaymentStatus.INIT) {
                return FacadeResponseMapper.toPaymentResponse(payment);
            }
            // 使用最新订单而非首次读取的快照，保证 D06 的“先判订单”基于当前提交状态。
            Order latestOrder = orderDomainFacade.getByOrderNo(orderNo);
            PaymentDomainService.assertCanInitiate(latestOrder, payment);
            // 上述守卫在“订单 CREATED 且已有非 INIT 支付单”时必抛 5103，这里仅作防御。
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        log.error("支付单并发创建后重查仍无记录，无法确认支付单是否生成：orderNo={}, reason={}",
                orderNo, describeReason(exception), exception);
        throw new BizException(ErrorCode.CONFLICT, "支付单并发创建冲突，请重试");
    }

    /** 日志中保留唯一冲突异常类型与消息，用于排查数据库完整性异常。 */
    private static String describeReason(Throwable throwable) {
        return throwable.getClass().getSimpleName() + ": " + throwable.getMessage();
    }

    /** 生成满足支付单号长度约束的场景内唯一编号。 */
    private static String newPaymentNo() {
        return PAYMENT_NO_PREFIX + UUID.randomUUID().toString().replace("-", "");
    }
}
