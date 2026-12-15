package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 商品领域门面：商品聚合（SPU + SKU）的原子能力，扣库存走仓储条件更新。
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

    /**
     * 创建商品聚合：状态缺省 DRAFT，SKU 缺省可售；价格/库存为空即拒绝，避免落库时才炸。
     */
    @Override
    public Product create(Product product) {
        if (product == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        product.setStatus(resolveStatus(product.getStatus(), ProductStatusEnum.DRAFT));
        normalizeSkus(product);
        return productRepository.save(product);
    }

    /**
     * 按 id 查询商品聚合（含全部 SKU）。
     */
    @Override
    public Product getById(Long id) {
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND));
    }

    /**
     * 分页查询：status 非法值统一在入口按 4102 拒绝，合法值归一成枚举 code 再下传。
     */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, String status, Long categoryId) {
        if (page < 1 || size < 1) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        ProductStatusEnum statusEnum = ProductStatusEnum.from(status);
        return productRepository.page(page, size, keyword,
                statusEnum == null ? null : statusEnum.getCode(), categoryId);
    }

    /**
     * 修改售卖状态：先判存在再单字段更新；status 为空或非法都按 4102 拒绝。
     */
    @Override
    public void updateStatus(Long id, String status) {
        ProductStatusEnum target = ProductStatusEnum.from(status);
        if (target == null) {
            throw new BizException(ProductServiceErrorCode.PRODUCT_STATUS_INVALID);
        }
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        productRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.PRODUCT_NOT_FOUND));
        productRepository.updateStatus(id, target.getCode());
    }

    /**
     * 按 SKU id 查询 SKU。
     */
    @Override
    public Sku getSku(Long skuId) {
        if (skuId == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return skuRepository.findById(skuId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.SKU_NOT_FOUND));
    }

    /**
     * 条件更新扣库存：影响行数为 0 时先判存在性，区分 4201（不存在）与 4202（余量不足/不可售）。
     */
    @Override
    public void deductStock(Long skuId, Integer quantity) {
        if (skuId == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (quantity == null || quantity <= 0) {
            throw new BizException(ProductServiceErrorCode.STOCK_INVALID);
        }
        if (skuRepository.deductStock(skuId, quantity)) {
            return;
        }
        if (skuRepository.findById(skuId).isEmpty()) {
            throw new BizException(ProductServiceErrorCode.SKU_NOT_FOUND);
        }
        throw new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH);
    }

    /**
     * 状态归一：未传用默认值，非法值由枚举 from 抛 4102。
     */
    private String resolveStatus(String status, ProductStatusEnum defaultStatus) {
        ProductStatusEnum parsed = ProductStatusEnum.from(status);
        return (parsed == null ? defaultStatus : parsed).getCode();
    }

    /**
     * SKU 落库前的最小规范化：空列表补空集合、价格库存不得为空、状态缺省可售。
     */
    private void normalizeSkus(Product product) {
        List<Sku> skus = product.getSkus();
        if (skus == null) {
            product.setSkus(new ArrayList<>());
            return;
        }
        for (Sku sku : skus) {
            if (sku == null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            if (sku.getPrice() == null || sku.getPrice().getValue() == null) {
                throw new BizException(ProductServiceErrorCode.PRICE_INVALID);
            }
            if (sku.getStock() == null || sku.getStock().getValue() == null) {
                throw new BizException(ProductServiceErrorCode.STOCK_INVALID);
            }
            if (sku.getStatus() == null) {
                sku.setStatus(CommonStatusEnum.ENABLED.getCode());
            }
        }
    }
}
