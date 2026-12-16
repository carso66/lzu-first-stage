package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 商品写操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    /** 发布商品。 */
    @Override
    public ProductResponse createProduct(ProductCreateRequest request) {
        throw new UnsupportedOperationException("待 S2 评审后实现发布商品");
    }

    /** 上架商品。 */
    @Override
    public void onShelf(Long id) {
        throw new UnsupportedOperationException("待 S2 评审后实现上架商品");
    }

    /** 下架商品。 */
    @Override
    public void offShelf(Long id) {
        throw new UnsupportedOperationException("待 S2 评审后实现下架商品");
    }

    /** 扣减规格库存。 */
    @Override
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        throw new UnsupportedOperationException("待 S2 评审后实现扣减规格库存");
    }
}
