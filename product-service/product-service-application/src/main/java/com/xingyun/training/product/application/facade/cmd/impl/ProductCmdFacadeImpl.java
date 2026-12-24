package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.config.UserContextHolder;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 商品写操作门面实现：卖家身份与跨服务校验在写事务外完成，通过代理进入本地写事务。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    private static final String ROLE_SELLER = "SELLER";

    private final UserAbilityProvider userAbilityProvider;
    private final ProductWriteTxService productWriteTxService;
    private final ProductDomainFacade productDomainFacade;

    /** 发布商品：先在事务外校验卖家资格，再开启本地事务写入草稿商品及规格。 */
    @Override
    public ProductResponse createProduct(ProductCreateRequest request) {
        assertSellerEnabled();
        return productWriteTxService.createProduct(request);
    }

    /** 上架商品：先在事务外校验卖家资格，再开启本地事务复检并上架。 */
    @Override
    public void onShelf(Long id) {
        assertSellerEnabled();
        productWriteTxService.onShelf(id);
    }

    /** 下架商品：先在事务外校验卖家资格，再开启本地事务下架。 */
    @Override
    public void offShelf(Long id) {
        assertSellerEnabled();
        productWriteTxService.offShelf(id);
    }

    /** 扣减规格库存：在本地写事务内执行数量校验与原子扣减。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        if (request == null || request.getQuantity() == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        productDomainFacade.deductStock(skuId, request.getQuantity());
        return true;
    }

    /** 在本地写事务中回补单个 SKU 已扣减的库存。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restoreStock(Long skuId, StockRestoreRequest request) {
        if (request == null || request.getQuantity() == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        productDomainFacade.restoreStock(skuId, request.getQuantity());
        return true;
    }

    private void assertSellerEnabled() {
        UserContext context = UserContextHolder.get();
        if (context == null || context.getAccountId() == null) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        if (!ROLE_SELLER.equalsIgnoreCase(context.getRole())) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        if (!userAbilityProvider.getDefault().isSellerEnabled(context.getAccountId())) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
    }
}
