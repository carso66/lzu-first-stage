package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;

/**
 * <p> @description 商品领域门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class ProductDomainFacadeImpl implements ProductDomainFacade {

    private final ProductRepository productRepository;
    private final SkuRepository skuRepository;

    public ProductDomainFacadeImpl(ProductRepository productRepository, SkuRepository skuRepository) {
        this.productRepository = productRepository;
        this.skuRepository = skuRepository;
    }

    /** 保存商品聚合。 */
    @Override
    public Product create(Product product) {
        return productRepository.save(product);
    }

    /** 按商品 id 查询。 */
    @Override
    public Product getById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND));
    }

    /** 按 SKU id 查询所属商品聚合。 */
    @Override
    public Product getBySkuId(Long skuId) {
        return productRepository.findBySkuId(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
    }

    /** 分页查询。 */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        return productRepository.page(page, size, keyword, status, categoryId);
    }

    /** 更新商品状态。 */
    @Override
    public void updateStatus(Long id, ProductStatus status) {
        productRepository.updateStatus(id, status);
    }

    /** 条件更新扣减库存：先校验商品 ON、SKU 启用，再执行带商品状态谓词的条件更新。 */
    @Override
    public boolean deductStock(Long skuId, int quantity) {
        ProductDomainService.validateDeductQuantity(quantity);
        Product product = productRepository.findBySkuId(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
        ProductDomainService.validateDeductible(product, skuId);
        boolean deducted = skuRepository.deductStock(skuId, quantity);
        if (!deducted) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }
}
