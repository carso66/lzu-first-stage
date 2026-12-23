package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;

import java.util.List;

/**
 * <p> @description 订单静态领域服务，定义买家校验、计价快照和状态流转规则。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
public final class OrderDomainService {

    private OrderDomainService() {
    }

    /** 核对买家资料的账号和买家 ID 与登录身份一致，且账号和买家均已启用，否则抛出 FORBIDDEN。 */
    public static void assertBuyerCanOrder(Long accountId, Long buyerId, BuyerInfo buyer) {
        throw new UnsupportedOperationException("领域规则在第九步实现");
    }

    /** 校验规格及所属商品可售性、库存和购买数量，并按服务端单价生成明细快照。 */
    public static OrderItem createItem(SkuInfo sku, Integer quantity) {
        throw new UnsupportedOperationException("领域规则在第九步实现");
    }

    /** 由买家及明细快照创建待支付订单，汇总金额时校验溢出。 */
    public static Order create(String orderNo, BuyerInfo buyer, List<OrderItem> items) {
        throw new UnsupportedOperationException("领域规则在第九步实现");
    }

    /** 校验订单能否发起支付，已支付时抛出 DUPLICATE_PAY，其他非法状态抛出 INVALID_STATUS。 */
    public static void assertPayable(Order order) {
        throw new UnsupportedOperationException("领域规则在第九步实现");
    }

    /** 将待支付订单标记为已支付。 */
    public static void markPaid(Order order) {
        requireCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);
    }

    /** 将待支付订单标记为已取消。 */
    public static void cancel(Order order) {
        requireCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.CANCELLED);
    }

    private static void requireCreated(Order order) {
        if (order == null || order.getOrderInfo() == null
                || order.getOrderInfo().getStatus() != OrderStatusEnum.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }
}
