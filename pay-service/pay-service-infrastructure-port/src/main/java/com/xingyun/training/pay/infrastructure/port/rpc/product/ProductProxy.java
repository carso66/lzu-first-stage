package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.function.Supplier;

/**
 * <p> @description 复用商品服务的 Feign 契约，验证读写响应和转换错误。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Component
@RequiredArgsConstructor
public class ProductProxy {

    private final ProductFacade productFacade;
    private final ObjectMapper objectMapper;

    /** 查询 SKU 规格信息。 */
    public SkuResponse getSku(Long skuId) {
        return read(() -> productFacade.getSku(skuId), ErrorCode.SKU_NOT_FOUND);
    }

    /** 查询规格所属商品信息。 */
    public ProductResponse getProduct(Long productId) {
        return read(() -> productFacade.detail(productId), ErrorCode.PRODUCT_NOT_FOUND);
    }

    /** 扣减指定 SKU 的库存，业务库存冲突转换为支付服务的库存不足。 */
    public void deductStock(Long skuId, Integer quantity, String deductRequestId) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        write(() -> productFacade.deductStock(skuId, request), true);
    }

    /** 回补指定 SKU 的库存，只有成功响应才确认回补完成。 */
    public void restoreStock(Long skuId, Integer quantity, String deductRequestId) {
        StockRestoreRequest request = new StockRestoreRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        write(() -> productFacade.restoreStock(skuId, request), false);
    }

    private <T> T read(Supplier<ApiResponse<T>> request, ErrorCode missing) {
        ApiResponse<T> response;
        try {
            response = request.get();
        } catch (FeignException.NotFound exception) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        } catch (FeignException exception) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        if (response != null && (response.getCode() == missing.getCode()
                || response.getCode() == ErrorCode.NOT_FOUND.getCode())) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        if (response == null || response.getCode() != ErrorCode.SUCCESS.getCode()
                || response.getData() == null) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        return response.getData();
    }

    private void write(Supplier<ApiResponse<Boolean>> request, boolean deducting) {
        ApiResponse<Boolean> response;
        try {
            response = request.get();
        } catch (FeignException exception) {
            if (deducting && exception instanceof FeignException.Conflict && isStockConflict(exception)) {
                throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
            }
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        if (deducting && response != null && response.getCode() == ErrorCode.STOCK_NOT_ENOUGH.getCode()) {
            throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        if (response == null || response.getCode() != ErrorCode.SUCCESS.getCode()
                || !Boolean.TRUE.equals(response.getData())) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
    }

    private boolean isStockConflict(FeignException exception) {
        try {
            return objectMapper.readTree(exception.contentUTF8()).path("code").intValue()
                    == ErrorCode.STOCK_NOT_ENOUGH.getCode();
        } catch (IOException ignored) {
            return false;
        }
    }
}
