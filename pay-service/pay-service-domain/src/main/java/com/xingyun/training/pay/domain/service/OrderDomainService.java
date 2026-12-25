package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 订单领域规则入口：纯静态、无 Spring、无数据库，可用纯 JUnit 5 测试。
 * 所有状态守卫和计价规则集中在这里，应用层不得自行复制一套判断。
 */
public final class OrderDomainService {

    /** 与 order_item.product_name 的列长度保持一致。 */
    private static final int PRODUCT_NAME_MAX_LENGTH = 128;
    /** 与 orders.order_no 的列长度保持一致。 */
    private static final int ORDER_NO_MAX_LENGTH = 64;

    private OrderDomainService() {
    }

    /**
     * 买家必须存在且 status==1，否则抛 BizException(FORBIDDEN 403)。
     * 下单时它先于任何商品域调用执行。
     */
    public static void assertBuyerEnabled(BuyerInfo buyer) {
        if (buyer == null || !Integer.valueOf(1).equals(buyer.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "当前买家不存在或未启用");
        }
    }

    /**
     * 订单归属校验：order.buyerId 必须等于当前买家 buyerId，
     * 否则抛 BizException(FORBIDDEN 403)。所有按单号访问订单的入口都要调用。
     */
    public static void assertOwner(Order order, Long buyerId) {
        // 当前买家编号或订单聚合缺失时同样不能通过；对象相等判断避免拆箱空指针。
        if (order == null || buyerId == null || buyerId <= 0
                || !Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该订单");
        }
    }

    /**
     * SKU 必须存在、productStatus==ON 且 status==1，否则抛
     * BizException(PARAM_ERROR 400)。仅判断可售资格，库存数量由扣库存接口最终判断。
     */
    public static void assertSkuPurchasable(SkuInfo sku) {
        // stock 只是查询时快照、sellable 也不是扣减结果，两者均不能作为本方法的拒绝依据。
        if (sku == null || !"ON".equals(sku.getProductStatus())
                || !Integer.valueOf(1).equals(sku.getStatus())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "SKU 不存在或不可售");
        }
    }

    /**
     * 由服务端实时单价和购买数量构造 CREATED 订单（含明细快照）。
     * 校验明细非空、skuId 为正且不重复、数量≥1、单价≥0、商品名非空且不超过 128 字符；
     * 逐条计算 amount=price×quantity，金额乘加溢出按 PARAM_ERROR 拒绝。
     */
    public static Order createOrder(String orderNo, Long buyerId, List<OrderItem> items) {
        requireOrderHeader(orderNo, buyerId);
        if (items == null || items.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "订单明细不能为空");
        }

        List<OrderItem> snapshots = new ArrayList<>(items.size());
        // D05-A：同一订单不允许出现重复 skuId，在计价和扣库存之前先做完整校验。
        Set<Long> seenSkuIds = new HashSet<>();
        long totalAmount = 0L;
        for (OrderItem source : items) {
            if (source == null || source.getSkuId() == null || source.getSkuId() <= 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "订单明细或 SKU 编号不合法");
            }
            if (!seenSkuIds.add(source.getSkuId())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "订单明细中 SKU 编号重复: " + source.getSkuId());
            }
            if (source.getQuantity() == null || source.getQuantity() < 1) {
                throw new BizException(ErrorCode.PARAM_ERROR, "购买数量必须大于等于 1");
            }
            if (source.getPrice() == null || source.getPrice() < 0) {
                throw new BizException(ErrorCode.PARAM_ERROR, "商品单价不能为负数");
            }
            if (source.getProductName() == null || source.getProductName().isBlank()
                    || source.getProductName().length() > PRODUCT_NAME_MAX_LENGTH) {
                throw new BizException(ErrorCode.PARAM_ERROR, "商品名称不能为空且不能超过 128 字符");
            }

            long itemAmount;
            try {
                // 按服务端传入的实时单价重新计算；不使用来源对象里已有的 amount 字段。
                itemAmount = Math.multiplyExact(source.getPrice(), (long) source.getQuantity());
                totalAmount = Math.addExact(totalAmount, itemAmount);
            } catch (ArithmeticException exception) {
                throw new BizException(ErrorCode.PARAM_ERROR, "订单金额溢出");
            }

            // 新建明细对象，复制快照字段；来源对象或来源列表后续修改不会影响订单。
            OrderItem snapshot = new OrderItem();
            snapshot.setOrderNo(orderNo);
            snapshot.setSkuId(source.getSkuId());
            snapshot.setProductName(source.getProductName());
            snapshot.setPrice(source.getPrice());
            snapshot.setQuantity(source.getQuantity());
            snapshot.setAmount(itemAmount);
            snapshots.add(snapshot);
        }

        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(totalAmount);
        order.setItems(snapshots);
        return order;
    }

    /**
     * 仅 CREATED 订单允许发起支付，否则抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanPay(Order order) {
        if (order == null || order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(ErrorCode.INVALID_STATUS, "当前订单状态不允许发起支付");
        }
    }

    /**
     * 仅 CREATED 订单允许转为 PAID，否则抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanMarkPaid(Order order) {
        if (order == null || order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(ErrorCode.INVALID_STATUS, "当前订单状态不允许标记为已支付");
        }
    }

    /** 校验订单号与买家编号这两个聚合级不变量，避免半成品订单进入后续计价。 */
    private static void requireOrderHeader(String orderNo, Long buyerId) {
        if (orderNo == null || orderNo.isBlank() || orderNo.length() > ORDER_NO_MAX_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR, "订单号不能为空且不能超过 64 字符");
        }
        if (buyerId == null || buyerId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "买家编号不合法");
        }
    }
}
