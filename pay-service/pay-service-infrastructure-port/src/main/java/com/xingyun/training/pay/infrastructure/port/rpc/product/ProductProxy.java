package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.xingyun.training.pay.infrastructure.port.rpc.PayUpstreamFeignConfig;
import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 支付服务调用商品域的 Feign 客户端。
 * <p>W3 本轮第 8 步新增。下面的中文标题和分组与当前 W2 商品服务的 Swagger 对应。
 * 在商品服务 Swagger 中按分组找接口，调用时携带有效的 {@code Authorization}。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@FeignClient(name = "product-service", contextId = "payProductProxy", configuration = PayUpstreamFeignConfig.class)
public interface ProductProxy {

    /**
     * 查询 SKU，Swagger 分组为「SKU 内部接口」。
     * <p>对应 {@code GET /internal/skus/{skuId}}。下单前读取规格单价（分）、剩余库存、
     * 可售状态和所属商品 ID。只想看库存时，可以用这条接口。
     *
     * @param skuId 商品规格 ID，可从商品详情的 SKU 列表取得
     * @return 包含规格 ID、商品 ID、单价、库存和状态的上游响应
     */
    @GetMapping("/internal/skus/{skuId}")
    Response getSku(@PathVariable("skuId") Long skuId);

    /**
     * 查询商品详情，Swagger 分组为「商品接口」。
     * <p>对应 {@code GET /api/products/{id}}。路径中的 {@code id} 填上一条 SKU 查询返回的
     * {@code productId}。支付服务用这里的商品名称和上架状态补齐下单所需信息。
     *
     * @param productId 商品 ID（SPU）
     * @return 包含商品名称、上架状态及 SKU 列表的上游响应
     */
    @GetMapping("/api/products/{id}")
    Response getProduct(@PathVariable("id") Long productId);

    /**
     * 扣减 SKU 库存，Swagger 分组为「SKU 内部接口」。
     * <p>对应 {@code POST /internal/skus/{skuId}/deduct}。例如传入
     * {@code {"quantity":2}}，商品服务会尝试从该规格扣减 2 件，成功后库存会减少。
     * 只想核对库存时应调用「查询 SKU」。
     *
     * @param skuId 要扣减库存的商品规格 ID
     * @param request 扣减数量，请求体字段为 {@code quantity}
     * @return 商品域响应，{@code code=0} 且 {@code data=true} 表示确认扣减成功
     */
    @PostMapping("/internal/skus/{skuId}/deduct")
    Response deductStock(@PathVariable("skuId") Long skuId, @RequestBody DeductRequest request);

    /**
     * 商品域扣库存的请求体。
     *
     * @param quantity 购买数量
     */
    record DeductRequest(int quantity) {
    }
}
