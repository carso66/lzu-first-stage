package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;

/** 提供商品主记录的读写和加锁查询。 */
@Service
@RequiredArgsConstructor
public class ProductDomainFacadeImpl implements ProductDomainFacade {
    private final ProductRepository repository;

    @Override
    public Product getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    @Override
    public Product getByIdForUpdate(Long id) {
        return repository.findByIdForUpdate(id).orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        return repository.page(page, size, keyword, status, categoryId);
    }

    @Override
    public Product save(Product product) { return repository.save(product); }

    @Override
    public void update(Long id, Consumer<Product> changes) { repository.update(id, changes); }
}
