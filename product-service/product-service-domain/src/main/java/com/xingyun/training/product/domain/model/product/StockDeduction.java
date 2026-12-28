package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.model.StockDeductionStatus;
import lombok.Data;

/** 一笔可追踪的扣减及其全量回补状态。 */
@Data
public class StockDeduction {
    private String deductRequestId;
    private Long skuId;
    private Integer quantity;
    private Long accountId;
    private Long buyerId;
    private StockDeductionStatus status;
    private Long createdAt;
    private Long updatedAt;
}
