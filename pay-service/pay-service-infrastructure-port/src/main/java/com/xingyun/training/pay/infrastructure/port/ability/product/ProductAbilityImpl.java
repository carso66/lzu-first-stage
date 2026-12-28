package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductRpcConverter;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * <p> @description 提供规格查询及单 SKU 库存扣减和回补能力。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class ProductAbilityImpl implements ProductAbility {

    private final ProductProxy productProxy;

    /** 返回 Feign 能力实现的标识。 */
    @Override
    public String provider() {
        return AbilityConstants.FEIGN;
    }

    /** 查询规格，按本次查询复用已读取的商品详情。 */
    @Override
    public Map<Long, SkuInfo> getSkus(Collection<Long> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ProductResponse> products = new HashMap<>();
        Map<Long, SkuInfo> skus = new LinkedHashMap<>();
        for (Long skuId : skuIds) {
            if (skuId == null || skuId <= 0) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
            skus.computeIfAbsent(skuId, id -> loadSku(id, products));
        }
        return skus;
    }

    /** 校验请求参数并扣减单个 SKU。 */
    @Override
    public void deductStock(Long skuId, Integer quantity, String deductRequestId) {
        validateStockChange(skuId, quantity, deductRequestId);
        productProxy.deductStock(skuId, quantity, deductRequestId);
    }

    /** 校验请求参数并回补单个 SKU。 */
    @Override
    public void restoreStock(Long skuId, Integer quantity, String deductRequestId) {
        validateStockChange(skuId, quantity, deductRequestId);
        productProxy.restoreStock(skuId, quantity, deductRequestId);
    }

    private SkuInfo loadSku(Long skuId, Map<Long, ProductResponse> products) {
        SkuResponse sku = productProxy.getSku(skuId);
        if (!skuId.equals(sku.getId()) || sku.getProductId() == null || sku.getProductId() <= 0
                || sku.getPrice() == null || sku.getStock() == null || sku.getStatus() == null) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        ProductResponse product = products.computeIfAbsent(sku.getProductId(), productProxy::getProduct);
        if (!sku.getProductId().equals(product.getId()) || product.getName() == null || product.getName().isBlank()) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        return ProductRpcConverter.INSTANCE.toSkuInfo(sku, product);
    }

    private void validateStockChange(Long skuId, Integer quantity, String deductRequestId) {
        if (skuId == null || skuId <= 0 || quantity == null || quantity <= 0
                || deductRequestId == null || !deductRequestId.matches("[A-Za-z0-9_-]{1,128}")) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
    }
}
