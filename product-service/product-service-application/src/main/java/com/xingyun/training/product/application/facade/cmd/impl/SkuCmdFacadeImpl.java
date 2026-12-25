package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.cmd.SkuCmdFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.security.BuyerRoleGuard;
import com.xingyun.training.product.application.security.SellerRoleGuard;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * SKU 写门面实现。
 */
@Service
public class SkuCmdFacadeImpl implements SkuCmdFacade {

    private final SkuDomainFacade skuDomainFacade;

    public SkuCmdFacadeImpl(SkuDomainFacade skuDomainFacade) {
        this.skuDomainFacade = skuDomainFacade;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductStock(Long skuId, StockDeductRequest request) {
        String deductRequestId = request.getDeductRequestId();
        if (deductRequestId == null || deductRequestId.isBlank()) {
            SellerRoleGuard.assertSeller();
            return skuDomainFacade.deductStock(skuId, request.getQuantity());
        }
        LoginUser user = requireBuyer();
        SkuDeductRecord record = new SkuDeductRecord();
        record.setDeductRequestId(deductRequestId);
        record.setSkuId(skuId);
        record.setQuantity(request.getQuantity());
        record.setBuyerId(user.getUserId());
        record.setAccountId(user.getAccountId());
        record.setStatus(SkuDeductRecord.STATUS_DEDUCTED);
        return skuDomainFacade.deductStock(skuId, request.getQuantity(), record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restoreStock(Long skuId, StockRestoreRequest request) {
        String deductRequestId = request.getDeductRequestId();
        if (deductRequestId == null || deductRequestId.isBlank()) {
            SellerRoleGuard.assertSeller();
            return skuDomainFacade.restoreStock(skuId, request.getQuantity());
        }
        LoginUser user = requireBuyer();
        SkuDeductRecord record = skuDomainFacade.findDeductRecord(deductRequestId)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.DEDUCT_RECORD_NOT_FOUND));
        if (SkuDeductRecord.STATUS_RESTORED.equals(record.getStatus())) {
            return true;
        }
        if (!Objects.equals(user.getUserId(), record.getBuyerId())) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        return skuDomainFacade.restoreStock(skuId, request.getQuantity(), record);
    }

    private LoginUser requireBuyer() {
        BuyerRoleGuard.assertBuyer();
        LoginUser user = UserContext.get();
        if (user.getUserId() == null) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
