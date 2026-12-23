package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;

import java.util.List;

/**
 * 订单领域规则入口：纯静态、无 Spring、无数据库，可用纯 JUnit 5 测试。
 * 第 4 步只定义签名与规则，方法体在第 9 步实现；届时实体方法先调用这些守卫。
 */
public final class OrderDomainService {

    private OrderDomainService() {
    }

    /**
     * 买家必须存在且 status==1，否则抛 BizException(FORBIDDEN 403)。
     * 下单时它先于任何商品域调用执行。
     */
    public static void assertBuyerEnabled(BuyerInfo buyer) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 订单归属校验：order.buyerId 必须等于当前买家 buyerId，
     * 否则抛 BizException(FORBIDDEN 403)。所有按单号访问订单的入口都要调用。
     */
    public static void assertOwner(Order order, Long buyerId) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * SKU 必须存在、productStatus==ON 且 status==1，否则抛
     * BizException(PARAM_ERROR 400)。仅判断可售资格，库存数量由扣库存接口最终判断。
     */
    public static void assertSkuPurchasable(SkuInfo sku) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 由服务端实时单价和购买数量构造 CREATED 订单（含明细快照）。
     * 校验明细非空、skuId 为正且不重复、数量≥1、单价≥0、商品名非空且不超过 128 字符；
     * 逐条计算 amount=price×quantity，金额乘加溢出按 PARAM_ERROR 拒绝。
     */
    public static Order createOrder(String orderNo, Long buyerId, List<OrderItem> items) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 仅 CREATED 订单允许发起支付，否则抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanPay(Order order) {
        throw new UnsupportedOperationException("第 9 步实现");
    }

    /**
     * 仅 CREATED 订单允许转为 PAID，否则抛 BizException(INVALID_STATUS 5104)。
     */
    public static void assertCanMarkPaid(Order order) {
        throw new UnsupportedOperationException("第 9 步实现");
    }
}
