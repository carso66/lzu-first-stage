package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.converter.ProductResponseConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.constants.AuthConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.service.ProductDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 编排商品发布、上下架和扣库存的事务。 */
@Service
@RequiredArgsConstructor
public class ProductCmdFacadeImpl implements ProductCmdFacade {
    private final UserAbilityProvider users;
    private final CategoryDomainFacade categories;
    private final AttributeTemplateDomainFacade templates;
    private final ProductDomainFacade products;
    private final SkuDomainFacade skus;

    /** 先核验卖家身份，再把商品和全部规格作为草稿一起保存。 */
    @Override
    @Transactional
    public ProductResponse publish(ProductCreateRequest request) {
        LoginUser login = requireSeller();
        users.verifySellerEnabled(request.getSellerId(), login.getAccountId());
        Long categoryId = request.getCategoryId();
        var category = categories.getById(categoryId);
        var rules = templates.list(categoryId);

        Product product = new Product();
        product.setName(request.getName().strip());
        product.setCategoryId(categoryId);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(request.getAttributes());
        if (request.getSkus() != null) {
            product.setSkus(request.getSkus().stream().map(this::toSku).toList());
        }
        ProductDomainService.checkPublish(product, category, rules);

        products.save(product);
        product.getSkus().forEach(sku -> sku.setProductId(product.getId()));
        skus.saveAll(product.getSkus());
        return ProductResponseConverter.INSTANCE.toResponse(product);
    }

    /** 锁定商品后，用最新的类目规则和规格再次检查上架条件。 */
    @Override
    @Transactional
    public void onShelf(Long productId) {
        requireSeller();
        Product product = products.getByIdForUpdate(productId);
        product.setSkus(skus.listByProductId(productId));
        var category = categories.getById(product.getCategoryId());
        ProductDomainService.checkOnShelf(product, category, templates.list(category.getId()));
        products.update(productId, edited -> edited.setStatus(ProductStatus.ON));
    }

    /** 与库存扣减使用同一条商品行锁。 */
    @Override
    @Transactional
    public void offShelf(Long productId) {
        requireSeller();
        products.getByIdForUpdate(productId);
        products.update(productId, edited -> edited.setStatus(ProductStatus.OFF));
    }

    /** 先区分规格不存在，再用单条条件更新处理库存不足或未启用。 */
    @Override
    @Transactional
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        Integer quantity = request.getQuantity();
        if (quantity == null || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        Sku sku = skus.getById(skuId);
        if (products.getByIdForUpdate(sku.getProductId()).getStatus() != ProductStatus.ON
                || !skus.deductStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }

    private Sku toSku(SkuRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "规格不能为空");
        }
        Sku sku = new Sku();
        sku.setSpec(request.getSpec());
        sku.setPrice(new Price(request.getPrice()));
        sku.setStock(new Stock(request.getStock()));
        CommonStatus status = request.getStatus() == null ? CommonStatus.ENABLED : CommonStatus.from(request.getStatus());
        sku.setStatus(status.getCode());
        return sku;
    }

    private LoginUser requireSeller() {
        LoginUser login = UserContext.get();
        if (login == null || login.getAccountId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!AuthConstants.SELLER_ROLE.equals(login.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return login;
    }
}
