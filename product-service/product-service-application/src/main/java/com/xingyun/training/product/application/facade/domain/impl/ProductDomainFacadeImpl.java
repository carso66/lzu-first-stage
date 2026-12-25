package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p> @description 商品领域门面实现：处理单聚合读写、SKU 提取及库存条件扣减。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class ProductDomainFacadeImpl implements ProductDomainFacade {

    private final ProductRepository productRepository;

    /** 新增商品及全部销售规格。 */
    @Override
    public Product create(Product product) {
        if (product == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return productRepository.save(product);
    }

    /** 根据主键查询完整商品聚合，缺失时抛出商品不存在异常。 */
    @Override
    public Product getById(Long id) {
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND);
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND));
    }

    /** 分页查询商品聚合。 */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatusEnum status, Long categoryId) {
        return productRepository.page(page, size, keyword, status, categoryId);
    }

    /** 变更商品上下架状态。 */
    @Override
    public void updateStatus(Long id, ProductStatusEnum status) {
        productRepository.updateStatus(id, status);
    }

    /** 查询指定 SKU，缺失时抛出 SKU 不存在异常。 */
    @Override
    public Sku getSku(Long skuId) {
        if (skuId == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        Product product = productRepository.findBySkuId(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
        if (product.getSkus() == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        return product.getSkus().stream()
                .filter(sku -> sku != null && Objects.equals(skuId, sku.getId()))
                .findFirst()
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
    }

    /** 校验数量并执行条件扣减，规格缺失抛 4201，未上架、余量不足或不可售抛 4202。 */
    @Override
    public void deductStock(Long skuId, int quantity) {
        ProductDomainService.validateDeductQuantity(quantity);
        if (skuId == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        Product product = productRepository.findBySkuId(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
        if (product.getStatus() != ProductStatusEnum.ON) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
        boolean deducted = productRepository.deductStock(skuId, quantity);
        if (!deducted) {
            throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    /** 原子回补库存，按规格是否存在区分未找到与写入失败。 */
    @Override
    public void restoreStock(Long skuId, int quantity) {
        ProductDomainService.validateStockQuantity(quantity);
        if (skuId == null) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        if (!productRepository.restoreStock(skuId, quantity)) {
            getSku(skuId);
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
