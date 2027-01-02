package com.xingyun.training.pay.infrastructure.port.ability.product;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p> @description 商品能力实现：调用 product-service 并将下游 HTTP 状态翻译为 pay 错误码。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Slf4j
@Service
public class ProductAbilityImpl implements ProductAbility {

    private final ProductProxy productProxy;

    public ProductAbilityImpl(ProductProxy productProxy) {
        this.productProxy = productProxy;
    }

    @Override
    public SkuInfo getSku(Long skuId) {
        ApiResponse<SkuResponse> response;
        try {
            response = productProxy.getSku(skuId);
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new BizException(PayServiceErrorCode.NOT_FOUND);
            }
            log.error("调用 product-service 查询 SKU 失败，skuId={}, status={}", skuId, e.status(), e);
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        SkuResponse data = response == null ? null : response.getData();
        if (data == null) {
            throw new BizException(PayServiceErrorCode.NOT_FOUND);
        }
        SkuInfo info = new SkuInfo();
        info.setSkuId(data.getId());
        info.setProductId(data.getProductId());
        info.setProductName(data.getProductName());
        info.setSpec(data.getSpec());
        info.setPrice(data.getPrice());
        info.setStock(data.getStock());
        info.setStatus(data.getStatus());
        return info;
    }

    @Override
    public void deductStock(Long skuId, int quantity, String deductRequestId) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        ApiResponse<Boolean> response;
        try {
            response = productProxy.deductStock(skuId, request);
        } catch (FeignException e) {
            if (e.status() == 409) {
                throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
            }
            log.error("调用 product-service 扣减库存失败，skuId={}, status={}", skuId, e.status(), e);
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        Boolean data = response == null ? null : response.getData();
        if (!Boolean.TRUE.equals(data)) {
            throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    @Override
    public void restoreStock(Long skuId, int quantity, String deductRequestId) {
        StockRestoreRequest request = new StockRestoreRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        ApiResponse<Boolean> response;
        try {
            response = productProxy.restoreStock(skuId, request);
        } catch (FeignException e) {
            log.error("调用 product-service 回补库存失败，skuId={}, status={}", skuId, e.status(), e);
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        Boolean data = response == null ? null : response.getData();
        if (!Boolean.TRUE.equals(data)) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
