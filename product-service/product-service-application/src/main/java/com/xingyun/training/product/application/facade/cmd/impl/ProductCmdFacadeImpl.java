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
import com.xingyun.training.product.client.request.StockRestoreRequest;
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

import com.xingyun.training.product.application.facade.domain.StockDeductionDomainFacade;
import com.xingyun.training.product.domain.service.StockDeductionDomainService;
import com.xingyun.training.product.domain.model.product.StockDeduction;
import com.xingyun.training.product.common.model.StockDeductionStatus;
import java.util.List;

@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    private final UserAbilityProvider users;
    private final CategoryDomainFacade categories;
    private final AttributeTemplateDomainFacade templates;
    private final ProductDomainFacade products;
    private final SkuDomainFacade skus;
    private final StockDeductionDomainFacade deductions;

    public ProductCmdFacadeImpl(UserAbilityProvider users, CategoryDomainFacade categories,
                                AttributeTemplateDomainFacade templates, ProductDomainFacade products,
                                SkuDomainFacade skus, StockDeductionDomainFacade deductions) {
        this.users = users;
        this.categories = categories;
        this.templates = templates;
        this.products = products;
        this.skus = skus;
        this.deductions = deductions;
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
        LoginUser buyer = requireBuyer();
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Integer quantity = request.getQuantity();
        ProductDomainService.validateDeductQuantity(quantity);
        String requestId = request.getDeductRequestId();
        StockDeductionDomainService.validateRequestId(requestId, false);
        Sku sku = skus.getById(skuId);
        // 所有库存请求先锁商品行，再锁记录、更新 SKU，顺序保持一致。
        boolean onShelf = products.isOnShelfForDeduction(sku.getProductId());
        if (requestId != null) {
            var existing = deductions.findForUpdate(requestId);
            if (existing.isPresent()) {
                StockDeduction record = existing.get();
                StockDeductionDomainService.assertMatches(record, requestId, skuId, quantity,
                        buyer.getAccountId(), buyer.getUserId());
                if (record.getStatus() != StockDeductionStatus.DEDUCTED) {
                    throw new BizException(ErrorCode.STOCK_REQUEST_CONFLICT);
                }
                return true;
            }
        }
        if (!onShelf || !skus.deductStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        if (requestId != null) {
            deductions.save(StockDeductionDomainService.deducted(requestId, skuId, quantity,
                    buyer.getAccountId(), buyer.getUserId()));
        }
        return true;
    }

    @Override
    @Transactional
    public boolean restoreStock(Long skuId, StockRestoreRequest request) {
        LoginUser buyer = requireBuyer();
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        ProductDomainService.validateDeductQuantity(request.getQuantity());
        String requestId = request.getDeductRequestId();
        StockDeductionDomainService.validateRequestId(requestId, true);
        Sku sku = skus.getById(skuId);
        // 复用同一商品行锁以协调上下架和库存操作；回补不受其上架状态限制。
        products.isOnShelfForDeduction(sku.getProductId());
        StockDeduction record = deductions.findForUpdate(requestId)
                .orElseThrow(() -> new BizException(ErrorCode.STOCK_DEDUCTION_NOT_FOUND));
        StockDeductionDomainService.assertMatches(record, requestId, skuId, request.getQuantity(),
                buyer.getAccountId(), buyer.getUserId());
        if (record.getStatus() == StockDeductionStatus.RESTORED) {
            return true;
        }
        deductions.markRestored(requestId);
        // 加库存失败时，前面的记录更新也由本地事务回滚。
        skus.restoreStock(skuId, request.getQuantity());
        return true;
    }

    private LoginUser requireBuyer() {
        LoginUser user = UserContext.get();
        if (user == null || user.getAccountId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!"BUYER".equals(user.getRole()) || user.getUserId() == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return user;
    }
}
