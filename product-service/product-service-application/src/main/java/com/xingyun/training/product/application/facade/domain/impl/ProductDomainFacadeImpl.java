package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
        product.setSkus(readSkus(id));
        return product;
    }

    /** 锁仅由仓储取得，复用外层事务；先返回主表，让Cmd在访问其他数据之前检查本人。 */
    @Override
    public Product getByIdForUpdate(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BizException(ErrorCode.PRODUCT_NOT_FOUND));
        if (!Objects.equals(id, product.getId())) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return product;
    }

    /** 单规格读取先区分不存在；仓储返回错编号或缺失所属商品编号属于内部装配错误。 */
    @Override
    public Sku getSkuById(Long skuId) {
        if (skuId == null || skuId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Sku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> new BizException(ErrorCode.SKU_NOT_FOUND));
        if (!Objects.equals(skuId, sku.getId()) || sku.getProductId() == null || sku.getProductId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return sku;
    }

    /** 查询只读所属主表，不通过完整商品详情加载所有规格。 */
    @Override
    public Product getSkuProduct(Sku sku) {
        return readSkuProduct(sku, false);
    }

    /** 锁端口复用调用方可写事务；不能在此开一个读取后立即释放的短事务。 */
    @Override
    public Product getSkuProductForUpdate(Sku sku) {
        return readSkuProduct(sku, true);
    }

    /** 同聚合两张表在Java组合；孤立SKU是关系损坏，不误报普通商品不存在4101。 */
    private Product readSkuProduct(Sku sku, boolean forUpdate) {
        if (sku == null || sku.getId() == null || sku.getId() <= 0
                || sku.getProductId() == null || sku.getProductId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        Product product = (forUpdate ? productRepository.findByIdForUpdate(sku.getProductId())
                : productRepository.findById(sku.getProductId()))
                .orElseThrow(() -> new BizException(ErrorCode.INTERNAL_ERROR));
        if (!Objects.equals(sku.getProductId(), product.getId())) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return product;
    }

    /** 影响零行统一4202；前置存在性/启停检查与商品锁由Cmd协调，不伪造成功。 */
    @Override
    public void deductStock(Long skuId, int quantity) {
        if (skuId == null || skuId <= 0 || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        if (!skuRepository.deductStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
    }

    /** 与已有详情共用完整规格装配，只复制列表，不克隆或丢弃已持久化的SKU身份。 */
    @Override
    public void loadSkus(Product product) {
        if (product == null || product.getId() == null || product.getId() <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        product.setSkus(readSkus(product.getId()));
    }

    /** 原详情与持锁后的规格装配共用一次查询及关联校验，不悄悄过滤坏节点。 */
    private List<Sku> readSkus(Long id) {
        List<Sku> skus = skuRepository.findByProductId(id);
        if (skus == null || skus.stream().anyMatch(sku -> sku == null || !Objects.equals(id, sku.getProductId()))) {
            // 不过滤掉坏节点再返回“完整详情”，错关联属于内部数据/装配异常。
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return new ArrayList<>(skus);
    }

    /** 不在此处互调其他领域门面或决定重复状态；局部更新复用已审阅仓储。 */
    @Override
    public void updateStatus(Long id, ProductStatus status) {
        if (id == null || id <= 0 || status == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        productRepository.updateStatus(id, status);
    }

    /**
     * 商品列表先由数据库分页，再按本页编号一次批量读取规格。
     * 不调用其他领域门面、不重查类目/卖家、不逐商品查询；内存循环只负责分组挂接。
     */
    @Override
    public PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId) {
        if (page < 1 || size < 1 || size > PageConstants.MAX_SIZE
                || (categoryId != null && categoryId <= 0)) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        PageResult<Product> result = productRepository.page(page, size, keyword, status, categoryId);
        if (result == null || result.getList() == null || result.getTotal() < 0
                || result.getPage() != page || result.getSize() != size
                || result.getList().size() > size || result.getTotal() < result.getList().size()) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        // total可能大于0（页码超过末页），必须保留它，不能直接捏造total=0。
        if (result.getList().isEmpty()) {
            return PageResult.of(new ArrayList<>(), result.getTotal(), page, size);
        }
        Map<Long, List<Sku>> groups = new LinkedHashMap<>();
        for (Product product : result.getList()) {
            if (product == null || product.getId() == null || product.getId() <= 0
                    || groups.putIfAbsent(product.getId(), new ArrayList<>()) != null) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
        }
        List<Sku> batch = skuRepository.findByProductIds(new ArrayList<>(groups.keySet()));
        if (batch == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        Set<Long> skuIds = new HashSet<>();
        for (Sku sku : batch) {
            if (sku == null || sku.getId() == null || sku.getId() <= 0
                    || !groups.containsKey(sku.getProductId()) || !skuIds.add(sku.getId())) {
                // 错关联或重复规格是仓储/组装违约，不过滤后返回看似完整的分页。
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            groups.get(sku.getProductId()).add(sku);
        }
        // 全部关联检查通过后再挂接，保留主表页序和每个商品的规格相对顺序。
        for (Product product : result.getList()) {
            product.setSkus(groups.get(product.getId()));
        }
        return PageResult.of(new ArrayList<>(result.getList()), result.getTotal(), page, size);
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
