package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.cmd.CmdFacade;
import com.xingyun.training.product.application.facade.domain.DomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CmdFacadeImpl implements CmdFacade {
    private final DomainFacade domain;
    private final UserAbility userAbility;
    private final ProductPublishTransaction productPublishTransaction;

    public CmdFacadeImpl(DomainFacade domain, UserAbility userAbility,
                         ProductPublishTransaction productPublishTransaction) {
        this.domain = domain;
        this.userAbility = userAbility;
        this.productPublishTransaction = productPublishTransaction;
    }

    @Override @Transactional
    public Category createCategory(Category category) { return domain.createCategory(category); }

    @Override @Transactional
    public Category updateCategory(Long id, Category category) { return domain.updateCategory(id, category); }

    @Override @Transactional
    public AttributeTemplate createTemplate(AttributeTemplate template) { return domain.createTemplate(template); }

    @Override
    public Product publish(Product product) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !"SELLER".equals(loginUser.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        Long sellerId = loginUser.getUserId();
        userAbility.verifySellerEnabled(sellerId);
        return productPublishTransaction.publish(product);
    }

    @Override @Transactional
    public void onShelf(Long productId) { domain.onShelf(productId); }

    @Override @Transactional
    public void offShelf(Long productId) { domain.offShelf(productId); }

    @Override @Transactional
    public boolean deductStock(Long skuId, int quantity) {
        if (quantity < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "扣减数量必须大于 0");
        }
        Sku sku = domain.findSku(skuId).orElseThrow(() -> new BizException(ErrorCode.SKU_NOT_FOUND));
        domain.validateSkuForDeduction(sku);
        if (!domain.deductStock(skuId, quantity)) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }
}
