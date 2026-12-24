package com.xingyun.training.product.application.facade.impl.product;

import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 商品契约实现，委托给读写门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
@RequiredArgsConstructor
public class ProductFacadeImpl implements ProductFacade {

    private final ProductCmdFacade cmdFacade;
    private final ProductQueryFacade queryFacade;

    /** 发布商品。 */
    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ResponseUtil.success(cmdFacade.createProduct(request));
    }

    /** 查询商品详情。 */
    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ResponseUtil.success(queryFacade.detail(id));
    }

    /** 分页查询商品。 */
    @Override
    public ApiResponse<PageResult<ProductResponse>> page(
            int page,
            int size,
            String keyword,
            String status,
            Long categoryId) {
        return ResponseUtil.success(queryFacade.page(page, size, keyword, status, categoryId));
    }

    /** 上架商品。 */
    @Override
    public ApiResponse<Void> onShelf(Long id) {
        cmdFacade.onShelf(id);
        return ResponseUtil.success();
    }

    /** 下架商品。 */
    @Override
    public ApiResponse<Void> offShelf(Long id) {
        cmdFacade.offShelf(id);
        return ResponseUtil.success();
    }

    /** 查询交易规格。 */
    @Override
    public ApiResponse<SkuResponse> getSku(Long skuId) {
        return ResponseUtil.success(queryFacade.getSku(skuId));
    }

    /** 扣减规格库存。 */
    @Override
    public ApiResponse<Boolean> deductStock(Long skuId, StockDeductRequest request) {
        return ResponseUtil.success(cmdFacade.deductStock(skuId, request));
    }

    /** 回补单个 SKU 的库存。 */
    @Override
    public ApiResponse<Boolean> restoreStock(Long skuId, StockRestoreRequest request) {
        return ResponseUtil.success(cmdFacade.restoreStock(skuId, request));
    }
}
