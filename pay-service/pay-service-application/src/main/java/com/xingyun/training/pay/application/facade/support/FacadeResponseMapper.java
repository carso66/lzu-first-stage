package com.xingyun.training.pay.application.facade.support;

import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.model.payment.Payment;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用用例门面到 client 响应的字段映射器。
 *
 * <p>只复制对外契约字段，不暴露实体内部持久化字段（id/version/updatedAt）；
 * 只做字段转换，不查询数据库、不执行业务守卫，枚举状态按枚举名精确输出。
 * 第 11 步的 HTTP VO 转换器与此无关，避免在本层提前引入 Controller 依赖。
 */
public final class FacadeResponseMapper {

    /** 工具类不允许实例化。 */
    private FacadeResponseMapper() {
    }

    /** 将订单聚合映射为 OrderResponse，明细快照按订单内顺序原样复制。 */
    public static OrderResponse toOrderResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setOrderNo(order.getOrderNo());
        response.setBuyerId(order.getBuyerId());
        response.setStatus(order.getStatus() == null ? null : order.getStatus().name());
        response.setAmount(order.getAmount());
        response.setCreatedAt(order.getCreatedAt());

        if (order.getItems() != null) {
            List<OrderItemResponse> items = new ArrayList<>(order.getItems().size());
            for (OrderItem item : order.getItems()) {
                OrderItemResponse itemResponse = new OrderItemResponse();
                itemResponse.setSkuId(item.getSkuId());
                itemResponse.setProductName(item.getProductName());
                itemResponse.setPrice(item.getPrice());
                itemResponse.setQuantity(item.getQuantity());
                itemResponse.setAmount(item.getAmount());
                items.add(itemResponse);
            }
            response.setItems(items);
        }
        return response;
    }

    /** 将支付单聚合映射为对外 PaymentResponse，不暴露 id/version/时间等内部字段。 */
    public static PaymentResponse toPaymentResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.setPaymentNo(payment.getPaymentNo());
        response.setOrderNo(payment.getOrderNo());
        response.setAmount(payment.getAmount());
        response.setStatus(payment.getStatus() == null ? null : payment.getStatus().name());
        return response;
    }
}
