package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.StockDeductionStatus;
import com.xingyun.training.product.domain.model.product.StockDeduction;
import java.util.Objects;

/** 库存请求编号、归属与请求内容的无状态校验。 */
public final class StockDeductionDomainService {
    private StockDeductionDomainService() {
    }

    public static void validateRequestId(String requestId, boolean required) {
        if (requestId == null && !required) {
            return;
        }
        if (requestId == null || !requestId.matches("[A-Za-z0-9_-]{1,128}")) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    public static void assertMatches(StockDeduction record, String requestId, Long skuId, Integer quantity,
                                     Long accountId, Long buyerId) {
        if (!Objects.equals(record.getAccountId(), accountId)
                || !Objects.equals(record.getBuyerId(), buyerId)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (!Objects.equals(record.getDeductRequestId(), requestId)
                || !Objects.equals(record.getSkuId(), skuId)
                || !Objects.equals(record.getQuantity(), quantity)) {
            throw new BizException(ErrorCode.STOCK_REQUEST_CONFLICT);
        }
    }

    public static StockDeduction deducted(String requestId, Long skuId, Integer quantity,
                                          Long accountId, Long buyerId) {
        StockDeduction record = new StockDeduction();
        record.setDeductRequestId(requestId);
        record.setSkuId(skuId);
        record.setQuantity(quantity);
        record.setAccountId(accountId);
        record.setBuyerId(buyerId);
        record.setStatus(StockDeductionStatus.DEDUCTED);
        long now = System.currentTimeMillis();
        record.setCreatedAt(now);
        record.setUpdatedAt(now);
        return record;
    }
}
