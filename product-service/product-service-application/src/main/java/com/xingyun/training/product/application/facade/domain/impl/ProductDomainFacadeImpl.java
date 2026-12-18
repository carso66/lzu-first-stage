package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    @Override
    public Product create(Product product) {
        productRepository.save(product);
        if (product.getSkus() != null) {
            for (Sku sku : product.getSkus()) {
                sku.setProductId(product.getId());
                skuRepository.save(sku);
            }
        }
        return product;
    }

    @Override
    public Product getById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND));
        product.setSkus(skuRepository.listByProductId(product.getId()));
        return product;
    }

    @Override
    public void updateStatus(Long id, ProductStatus status) {
        getById(id);
        productRepository.updateStatus(id, status);
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        PageResult<Product> result = productRepository.page(page, size, keyword, status, categoryId);
        List<Long> productIds = result.getList().stream().map(Product::getId).toList();
        if (!productIds.isEmpty()) {
            Map<Long, List<Sku>> skuMap = skuRepository.listByProductIds(productIds).stream()
                    .collect(Collectors.groupingBy(Sku::getProductId));
            for (Product product : result.getList()) {
                product.setSkus(skuMap.getOrDefault(product.getId(), List.of()));
            }
        }
        return result;
    }
}
