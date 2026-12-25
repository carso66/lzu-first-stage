package com.xingyun.training.pay.infrastructure.port.rpc.product;

/**
 * 商品域库存扣减请求的唯一字段；由 Feign 编码为 {"quantity": N}。
 * 独立于上游 StockDeductRequest 二方包，避免把上游 DTO 带入支付域。
 */
public record StockDeductPayload(int quantity) {
}
