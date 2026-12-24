package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    private final UserAbilityProvider users;
    private final CategoryDomainFacade categories;
    private final AttributeTemplateDomainFacade templates;
    private final ProductDomainFacade products;
    private final SkuDomainFacade skus;

    public ProductCmdFacadeImpl(UserAbilityProvider users, CategoryDomainFacade categories,
                                AttributeTemplateDomainFacade templates, ProductDomainFacade products,
                                SkuDomainFacade skus) {
        this.users = users;
        this.categories = categories;
        this.templates = templates;
        this.products = products;
        this.skus = skus;
    }

    @Override
    @Transactional
    public ProductResponse publish(ProductCreateRequest request) {
        Long sellerId = users.requireEnabledSeller();
        if (request.getName() == null || request.getName().isBlank() || request.getSkus() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Long categoryId = request.getCategoryId();
        Category category = categories.getById(categoryId);
        List<AttributeTemplate> rules = templates.listByCategoryId(categoryId);
        Product product = new Product();
        product.setSellerId(sellerId);
        product.setName(request.getName().strip());
        product.setCategoryId(categoryId);
        product.setAttributes(request.getAttributes());
        product.setSkus(request.getSkus().stream().map(this::newSku).toList());
        ProductDomainService.validateForPublish(product, category, rules);
        return ProductConverter.INSTANCE.toResponse(products.create(product));
    }

    private Sku newSku(SkuRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "SKU 不能为空");
        }
        Sku sku = new Sku();
        sku.setSpec(request.getSpec());
        sku.setPrice(Price.of(request.getPrice()));
        sku.setStock(Stock.of(request.getStock()));
        return sku;
    }

    @Override
    @Transactional
    public void onShelf(Long id) {
        Product product = ownedProduct(id);
        Long categoryId = product.getCategoryId();
        ProductDomainService.validateForOnShelf(product, categories.getById(categoryId),
                templates.listByCategoryId(categoryId));
        products.updateStatus(id, ProductStatus.ON);
    }

    @Override
    @Transactional
    public void offShelf(Long id) {
        ownedProduct(id);
        products.updateStatus(id, ProductStatus.OFF);
    }

    private Product ownedProduct(Long id) {
        Long sellerId = users.requireEnabledSeller();
        Product product = products.getById(id);
        ProductDomainService.assertOwner(product, sellerId);
        return product;
    }

    @Override
    @Transactional
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        LoginUser user = UserContext.get();
        if (user == null || user.getAccountId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!"BUYER".equals(user.getRole()) || user.getUserId() == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        Integer quantity = request.getQuantity();
        ProductDomainService.validateDeductQuantity(quantity);
        Sku sku = skus.getById(skuId);
        if (!products.isOnShelfForDeduction(sku.getProductId()) || !skus.deductStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }
}
