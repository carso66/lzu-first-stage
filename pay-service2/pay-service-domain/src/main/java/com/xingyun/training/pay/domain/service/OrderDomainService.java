package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderInfo;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description 订单静态领域服务，定义买家校验、计价快照和状态流转规则。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
public final class OrderDomainService {

    private static final int ENABLED_STATUS = 1;

    private OrderDomainService() {
    }

    /** 核对买家资料的账号和买家 ID 与登录身份一致，且账号和买家均已启用，否则抛出 FORBIDDEN。 */
    public static void assertBuyerCanOrder(Long accountId, Long buyerId, BuyerInfo buyer) {
        if (buyer == null || accountId == null || accountId <= 0 || buyerId == null || buyerId <= 0
                || !accountId.equals(buyer.getAccountId()) || !buyerId.equals(buyer.getBuyerId())
                || !Objects.equals(ENABLED_STATUS, buyer.getAccountStatus())
                || !Objects.equals(ENABLED_STATUS, buyer.getStatus())) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
    }

    /** 校验规格及所属商品可售性、库存和购买数量，并按服务端单价生成明细快照。 */
    public static OrderItem createItem(SkuInfo sku, Integer quantity) {
        if (quantity == null || quantity <= 0 || sku == null || sku.getSkuId() == null || sku.getSkuId() <= 0
                || !Objects.equals(ENABLED_STATUS, sku.getStatus())
                || !Objects.equals(SkuInfo.PRODUCT_ON_SHELF, sku.getProductStatus())
                || sku.getProductName() == null || sku.getProductName().isBlank()
                || sku.getPrice() == null || sku.getPrice() <= 0 || sku.getStock() == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        if (sku.getStock() < quantity) {
            throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        OrderItem item = new OrderItem();
        item.setSkuId(sku.getSkuId());
        item.setProductName(sku.getProductName());
        item.setPrice(sku.getPrice());
        item.setQuantity(quantity);
        try {
            item.setAmount(Math.multiplyExact(sku.getPrice(), quantity.longValue()));
        } catch (ArithmeticException exception) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        return item;
    }

    /** 由买家及明细快照创建待支付订单，汇总金额时校验溢出。 */
    public static Order create(String orderNo, BuyerInfo buyer, List<OrderItem> items) {
        if (orderNo == null || orderNo.isBlank() || items == null || items.isEmpty()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        if (buyer == null) {
            throw new BizException(PayServiceErrorCode.FORBIDDEN);
        }
        assertBuyerCanOrder(buyer.getAccountId(), buyer.getBuyerId(), buyer);

        Order order = new Order();
        OrderInfo info = order.getOrderInfo();
        info.setOrderNo(orderNo);
        info.setAccountId(buyer.getAccountId());
        info.setBuyerId(buyer.getBuyerId());
        info.setStatus(OrderStatusEnum.CREATED);
        info.setStockRestoreStatus(StockRestoreStatusEnum.NONE);
        info.setAmount(sumItems(items));
        order.setItems(List.copyOf(items));
        return order;
    }

    /** 校验订单能否发起支付，已支付时抛出 DUPLICATE_PAY，其他非法状态抛出 INVALID_STATUS。 */
    public static void assertPayable(Order order) {
        if (order != null && order.getOrderInfo() != null && order.getOrderInfo().getStatus() == OrderStatusEnum.PAID) {
            throw new BizException(PayServiceErrorCode.DUPLICATE_PAY);
        }
        assertCreated(order);
    }

    /** 将待支付订单标记为已支付。 */
    public static void markPaid(Order order) {
        assertCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);
    }

    /** 将待支付订单标记为已取消。 */
    public static void cancel(Order order) {
        assertCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.CANCELLED);
        order.getOrderInfo().setStockRestoreStatus(StockRestoreStatusEnum.PENDING);
    }

    /** 校验订单可以从 CREATED 流转。 */
    public static void assertCreated(Order order) {
        if (order == null || order.getOrderInfo() == null
                || order.getOrderInfo().getStatus() != OrderStatusEnum.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }

    private static long sumItems(List<OrderItem> items) {
        long amount = 0L;
        for (OrderItem item : items) {
            if (item == null || item.getAmount() == null || item.getAmount() <= 0) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
            try {
                amount = Math.addExact(amount, item.getAmount());
            } catch (ArithmeticException exception) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
        }
        return amount;
    }
}
