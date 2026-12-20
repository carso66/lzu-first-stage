package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 商品聚合的保存和加载。一个商品包含多条 SKU。 */
@Service
public class ProductDomainFacadeImpl implements ProductDomainFacade {

    private final ProductRepository productRepository;
    private final SkuRepository skuRepository;

    public ProductDomainFacadeImpl(ProductRepository productRepository, SkuRepository skuRepository) {
        this.productRepository = productRepository;
        this.skuRepository = skuRepository;
    }

    /** 使用命令层开启的事务，避免某条 SKU 保存失败时留下部分商品数据。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Product create(Product product) {
        if (product == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductDomainService.validateSkus(product.getSkus());
        product.setStatus(ProductStatus.DRAFT);
        Product saved = productRepository.save(product);
        for (Sku sku : product.getSkus()) {
            sku.setProductId(saved.getId());
            if (sku.getStatus() == null) {
                sku.setStatus(CommonStatus.ENABLED.getCode());
            }
            skuRepository.save(sku);
        }
        return saved;
    }

    @Override
    public Product getById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        product.setSkus(skuRepository.listByProductIds(List.of(id)));
        return product;
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        PageResult<Product> result = productRepository.page(page, size, keyword, status, categoryId);
        List<Product> products = result.getList();
        if (products.isEmpty()) {
            return result;
        }

        // 整页只查询一次 SKU，再按所属商品分组，保留原分页顺序和总数。
        List<Long> productIds = products.stream().map(Product::getId).toList();
        Map<Long, List<Sku>> skusByProduct = skuRepository.listByProductIds(productIds)
                .stream().collect(Collectors.groupingBy(Sku::getProductId));
        for (Product product : products) {
            product.setSkus(skusByProduct.getOrDefault(product.getId(), List.of()));
        }
        return result;
    }

    @Override
    public void updateStatus(Long id, ProductStatus status) {
        productRepository.updateStatus(id, status);
    }

    @Override
    public boolean isOnShelfForDeduction(Long id) {
        return productRepository.isOnShelfForDeduction(id);
    }
}
