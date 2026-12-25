package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;

import java.util.List;
import java.util.Objects;

/**
 * 订单计价、快照和状态校验规则。
 * <p>W3 本轮第 9 步实现第 4 步的定义。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public final class OrderDomainService {

    private OrderDomainService() {
    }

    /**
     * 重点方法：把一项购买请求转换为一条成交快照，并计算明细小计。
     *
     * <ol>
     *   <li>数量来自购买请求，SKU ID、可售状态、商品名和价格来自商品服务。
     *       任一必需项无效时，先报参数错误。</li>
     *   <li>金额以分为单位，使用 {@link Math#multiplyExact(long, long)} 计算单价乘数量。
     *       例如 1000 分乘 2 件得到 2000 分，超出 {@code long} 范围时直接报错。</li>
     *   <li>将本次的名称、成交价、数量和小计复制到新的 {@code OrderItem}。
     *       商家之后改名或改价，已生成的明细仍保留当时的值。</li>
     * </ol>
     *
     * @param sku 从商品服务取得的 SKU 信息
     * @param quantity 购买数量
     * @return 订单明细快照
     * @throws BizException SKU、单价或数量无效，或金额溢出时，错误码为 {@code PARAM_ERROR}
     */
    public static OrderItem createItemSnapshot(SkuInfo sku, Integer quantity) {
        if (sku == null || sku.getSkuId() == null || sku.getSkuId() <= 0
                || !Objects.equals(sku.getStatus(), SkuInfo.SALEABLE)
                || sku.getProductName() == null || sku.getProductName().isBlank()
                || sku.getPrice() == null || sku.getPrice() <= 0 || quantity == null || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        long subtotal;
        try {
            subtotal = Math.multiplyExact(sku.getPrice(), quantity.longValue());
        } catch (ArithmeticException exception) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        OrderItem item = new OrderItem();
        item.setSkuId(sku.getSkuId());
        item.setProductName(sku.getProductName());
        item.setPrice(sku.getPrice());
        item.setQuantity(quantity);
        item.setAmount(subtotal);
        return item;
    }

    /**
     * 重点方法：用已算好的明细小计得出订单总额。
     * <p>例如两条明细的小计是 2000 分和 2500 分，总额就是 4500 分。
     * 每一项小计都来自 {@link #createItemSnapshot(SkuInfo, Integer)}。
     * 即使每个小计单独都合法，累加仍可能越界，所以每次加法都用 {@link Math#addExact(long, long)}。
     * 下单编排会在首次扣库存前拿到完整的计价结果。
     *
     * @param items 待汇总的订单明细
     * @return 以分为单位的订单总额
     * @throws BizException 明细或小计无效，或金额溢出时，错误码为 {@code PARAM_ERROR}
     */
    public static Long calculateAmount(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        long total = 0L;
        try {
            for (OrderItem item : items) {
                if (item == null || item.getAmount() == null || item.getAmount() <= 0) {
                    throw new BizException(ErrorCode.PARAM_ERROR);
                }
                total = Math.addExact(total, item.getAmount());
            }
        } catch (ArithmeticException exception) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return total;
    }

    /**
     * 校验发起支付或首次成功回调时，订单是否仍处于 {@code CREATED}。
     * <p>这个方法通过后，订单状态保持原样。后续编排在实际写库时仍要以
     * {@code CREATED} 为条件，防止校验通过后订单状态又发生变化。
     *
     * @param order 待检查的订单
     * @throws BizException 订单处于非待支付状态时，错误码为 {@code INVALID_STATUS}
     */
    public static void requirePayable(Order order) {
        if (order == null || order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(ErrorCode.INVALID_STATUS);
        }
    }
}
