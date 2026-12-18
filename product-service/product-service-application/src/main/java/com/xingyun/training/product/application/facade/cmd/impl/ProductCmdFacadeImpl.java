package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 商品写操作门面实现：卖家校验在事务外，商品库写入在本地事务内。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    /** SKU 默认启用状态。 */
    private static final int SKU_ENABLED = 1;

    private final ProductDomainFacade productDomainFacade;
    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    private final UserAbility userAbility;
    private final TransactionTemplate transactionTemplate;

    public ProductCmdFacadeImpl(ProductDomainFacade productDomainFacade,
                                CategoryDomainFacade categoryDomainFacade,
                                AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                UserAbility userAbility,
                                PlatformTransactionManager transactionManager) {
        this.productDomainFacade = productDomainFacade;
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.userAbility = userAbility;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /** 发布商品：卖家校验（事务外）→ 本地事务内校验并原子落库 SPU + SKU。 */
    @Override
    public ProductResponse create(ProductCreateRequest request) {
        requireEnabledSeller();
        return transactionTemplate.execute(status -> {
            Category category = categoryDomainFacade.getById(request.getCategoryId());
            List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategory(request.getCategoryId());
            Product product = buildProduct(request);
            ProductDomainService.validateForPublish(product, category, templates);
            Product saved = productDomainFacade.create(product);
            return ProductConverter.INSTANCE.toResponse(saved);
        });
    }

    /** 上架：复检类目、必填属性与可用 SKU 后置为 ON。 */
    @Override
    public void onShelf(Long id) {
        requireEnabledSeller();
        transactionTemplate.executeWithoutResult(status -> {
            Product product = productDomainFacade.getById(id);
            Category category = categoryDomainFacade.getById(product.getCategoryId());
            List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategory(product.getCategoryId());
            ProductDomainService.validateForOnShelf(product, category, templates);
            productDomainFacade.updateStatus(id, ProductStatus.ON);
        });
    }

    /** 下架：商品存在即直接置为 OFF。 */
    @Override
    public void offShelf(Long id) {
        requireEnabledSeller();
        transactionTemplate.executeWithoutResult(status -> {
            productDomainFacade.getById(id);
            productDomainFacade.updateStatus(id, ProductStatus.OFF);
        });
    }

    /** 内部扣库存。 */
    @Override
    @Transactional
    public boolean deductStock(Long skuId, int quantity) {
        return productDomainFacade.deductStock(skuId, quantity);
    }

    /** 构建商品聚合（价格/库存经值对象校验后落库）。 */
    private Product buildProduct(ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setCategoryId(request.getCategoryId());
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(request.getAttributes());

        List<Sku> skus = new ArrayList<>();
        for (SkuRequest skuRequest : request.getSkus()) {
            Sku sku = new Sku();
            sku.setSpec(skuRequest.getSpec());
            sku.setPrice(Price.of(skuRequest.getPrice()).getCents());
            sku.setStock(Stock.of(skuRequest.getStock()).getQuantity());
            sku.setStatus(SKU_ENABLED);
            skus.add(sku);
        }
        product.setSkus(skus);
        return product;
    }

    /** 校验当前登录者为存在且启用的卖家。 */
    private void requireEnabledSeller() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!"SELLER".equals(loginUser.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅卖家可操作商品");
        }
        if (!userAbility.isSellerEnabled(loginUser.getAccountId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "卖家不存在或已禁用");
        }
    }
}
