package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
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
        return read(() -> productFacade.getSku(skuId), ProductServiceErrorCode.SKU_NOT_FOUND);
    }

    /** 查询规格所属商品信息。 */
    public ProductResponse getProduct(Long productId) {
        return read(() -> productFacade.detail(productId), ProductServiceErrorCode.PRODUCT_NOT_FOUND);
    }

    /** 扣减指定 SKU 的库存；目标商品契约仅接收数量，扣减编号不透传。 */
    public void deductStock(Long skuId, Integer quantity, String deductRequestId) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        write(() -> productFacade.deductStock(skuId, request), true);
    }

    /** 回补指定 SKU 的库存；目标商品契约仅接收数量，只有成功响应才确认完成。 */
    public void restoreStock(Long skuId, Integer quantity, String deductRequestId) {
        StockRestoreRequest request = new StockRestoreRequest();
        request.setQuantity(quantity);
        write(() -> productFacade.restoreStock(skuId, request), false);
    }

    private <T> T read(Supplier<ApiResponse<T>> request, ProductServiceErrorCode missing) {
        ApiResponse<T> response;
        try {
            response = request.get();
        } catch (FeignException.NotFound exception) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        } catch (FeignException exception) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
        if (response != null && (response.getCode() == missing.getCode()
                || response.getCode() == ProductServiceErrorCode.NOT_FOUND.getCode())) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        if (response == null || response.getCode() != ProductServiceErrorCode.SUCCESS.getCode()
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
        if (deducting && response != null && response.getCode() == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode()) {
            throw new BizException(PayServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        if (response == null || response.getCode() != ProductServiceErrorCode.SUCCESS.getCode()
                || !Boolean.TRUE.equals(response.getData())) {
            throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        }
    }

    private boolean isStockConflict(FeignException exception) {
        try {
            return objectMapper.readTree(exception.contentUTF8()).path("code").intValue()
                    == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode();
        } catch (IOException ignored) {
            return false;
        }
    }
}
