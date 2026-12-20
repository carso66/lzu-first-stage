package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 同一 Product 聚合的组合持久化与读取，不调用其他 DomainFacade 或远程服务。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Service
public class ProductDomainFacadeImpl implements ProductDomainFacade {
    /** 主表仓储，只新增/读取主表字段。 */
    private final ProductRepository productRepository;
    /** 同一聚合内的专用规格仓储，不是另一个 SKU 聚合。 */
    private final SkuRepository skuRepository;

    /** 构造注入两个领域端口，不引用具体基础设施。 */
    public ProductDomainFacadeImpl(ProductRepository productRepository, SkuRepository skuRepository) {
        this.productRepository = productRepository;
        this.skuRepository = skuRepository;
    }

    /** 任一保存失败直接传播，交由外层 Cmd 的 Spring 本地事务统一回滚。 */
    @Override
    public Product create(Product product) {
        assertNewAggregate(product);
        List<Sku> pendingSkus = product.getSkus();
        Product saved = productRepository.save(product);
        if (saved == null || saved.getId() == null || saved.getId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        List<Sku> savedSkus = new ArrayList<>(pendingSkus.size());
        for (Sku sku : pendingSkus) {
            sku.setProductId(saved.getId());
            Sku savedSku = skuRepository.save(sku);
            if (savedSku == null || savedSku.getId() == null || savedSku.getId() <= 0
                    || !Objects.equals(saved.getId(), savedSku.getProductId())) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            savedSkus.add(savedSku);
        }
        saved.setSkus(savedSkus);
        return saved;
    }

    /** 主表只读一次，规格只按商品批量读一次，保留全部状态和仓储顺序。 */
    @Override
    public Product getById(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        List<Sku> skus = skuRepository.findByProductId(id);
        if (skus == null || skus.stream().anyMatch(sku -> sku == null || !Objects.equals(id, sku.getProductId()))) {
            // 不过滤掉坏节点再返回“完整详情”，错关联属于内部数据/装配异常。
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        product.setSkus(new ArrayList<>(skus));
        return product;
    }

    /** 在任何写库之前拒绝已有编号或混入旧规格的内部误调用，不替代领域业务校验。 */
    private void assertNewAggregate(Product product) {
        if (product == null || product.getId() != null || product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        for (Sku sku : product.getSkus()) {
            if (sku == null || sku.getId() != null || sku.getProductId() != null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
        }
    }
}
