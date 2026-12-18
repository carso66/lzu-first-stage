package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import org.springframework.stereotype.Service;

/**
 * <p> @description 商品读操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class ProductQueryFacadeImpl implements ProductQueryFacade {

    /** 查询商品详情。 */
    @Override
    public ProductResponse detail(Long id) {
        throw new UnsupportedOperationException("待 S2 评审后实现查询商品详情");
    }

    /** 分页查询商品。 */
    @Override
    public PageResult<ProductResponse> page(
            int page,
            int size,
            String keyword,
            String status,
            Long categoryId) {
        throw new UnsupportedOperationException("待 S2 评审后实现分页查询商品");
    }

    /** 查询交易规格。 */
    @Override
    public SkuResponse getSku(Long skuId) {
        throw new UnsupportedOperationException("待 S2 评审后实现查询交易规格");
    }
}
