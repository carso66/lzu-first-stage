package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.ProductConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品写编排：发布/上下架校验有效卖家，内部扣减按商品状态与SKU条件更新，不附加卖家权限。
 * 上下架在远程校验完成后才锁商品行，锁覆盖归属检查、上架复检与局部状态更新。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {
    /** 类目是其他聚合，由 Cmd 加载，不在商品领域门面里互调。 */
    private final CategoryDomainFacade categoryDomainFacade;
    /** 只按直接类目查询模板，不自动继承。 */
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    /** 同一个商品聚合的组合持久化能力。 */
    private final ProductDomainFacade productDomainFacade;
    /** 发布/上下架先拒绝买家；内部扣库存不调用卖家角色检查。 */
    private final LoginAccessChecker loginAccessChecker;
    /** 每次查询真实有效卖家，不以角色通过代替实时资格。 */
    private final CurrentSellerResolver currentSellerResolver;

    /** 注入门面和身份组件，不直接访问 Mapper、PO、仓储实现或 Feign。 */
    public ProductCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                ProductDomainFacade productDomainFacade,
                                LoginAccessChecker loginAccessChecker,
                                CurrentSellerResolver currentSellerResolver) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.productDomainFacade = productDomainFacade;
        this.loginAccessChecker = loginAccessChecker;
        this.currentSellerResolver = currentSellerResolver;
    }

    /** 通过 Spring 代理调用时开启本地事务；任何 SKU 或响应转换失败都不能部分提交。 */
    @Override
    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        loginAccessChecker.requireSeller();
        List<Sku> skus = validateAndBuildSkus(request);
        SellerIdentity seller = currentSellerResolver.requireEffectiveSeller();
        Category category = categoryDomainFacade.getById(request.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategoryId(request.getCategoryId());
        Product product = ProductDomainService.create(request.getName(), category, seller,
                request.getAttributes(), skus, templates);
        return ProductConverter.INSTANCE.toResponse(productDomainFacade.create(product));
    }

    /**
     * 本次有效本人卖家复检后上架；事务由Spring代理开启，商品行锁直至提交/回滚才释放。
     * 身份请求发生在锁之前；原ON仍完整复检，成功但状态不变则不发UPDATE。
     */
    @Override
    @Transactional
    public void onShelf(Long id) {
        SellerIdentity seller = requireShelfSeller(id);
        Product product = productDomainFacade.getByIdForUpdate(id);
        ProductDomainService.assertOwnedBy(product, seller);
        Category category = categoryDomainFacade.getById(product.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategoryId(product.getCategoryId());
        productDomainFacade.loadSkus(product);
        if (ProductDomainService.onShelf(product, seller, category, templates)) {
            productDomainFacade.updateStatus(id, product.getStatus());
        }
    }

    /** 下架只锁主表，不加载类目/模板/SKU；被禁用卖家仍拒绝，原OFF合法成功但不更新。 */
    @Override
    @Transactional
    public void offShelf(Long id) {
        SellerIdentity seller = requireShelfSeller(id);
        Product product = productDomainFacade.getByIdForUpdate(id);
        if (ProductDomainService.offShelf(product, seller)) {
            productDomainFacade.updateStatus(id, product.getStatus());
        }
    }

    /**
     * 内部扣减不要求卖家身份或商品归属；HTTP登录沿用内部路径Token拦截器。
     * 先读SKU定位商品，再锁主表并检查最新商品状态，最后用条件UPDATE判定余量。
     */
    @Override
    @Transactional
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        if (skuId == null || skuId <= 0 || request == null
                || request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Sku sku = productDomainFacade.getSkuById(skuId);
        Product product = productDomainFacade.getSkuProductForUpdate(sku);
        ProductDomainService.assertStockDeductible(product, sku, request.getQuantity());
        productDomainFacade.deductStock(skuId, request.getQuantity());
        return true;
    }

    /** 先角色后编号，避免无权请求先读库；非法编号不远程查人，合法请求每次重新确认身份。 */
    private SellerIdentity requireShelfSeller(Long id) {
        loginAccessChecker.requireSeller();
        if (id == null || id <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return currentSellerResolver.requireEffectiveSeller();
    }

    /** 即使跳过 Bean Validation 本地调用，也先挡住非法输入，不先远程查人或读库。 */
    private List<Sku> validateAndBuildSkus(ProductCreateRequest request) {
        if (request == null || request.getName() == null || request.getCategoryId() == null
                || request.getCategoryId() <= 0 || request.getSkus() == null || request.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        String name = request.getName().trim();
        if (name.isBlank() || name.length() > ProductConstants.MAX_NAME_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        List<Sku> skus = new ArrayList<>(request.getSkus().size());
        for (SkuRequest sku : request.getSkus()) {
            if (sku == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            skus.add(ProductDomainService.createSku(sku.getSpec(), sku.getPrice(), sku.getStock(), sku.getStatus()));
        }
        return skus;
    }
}
