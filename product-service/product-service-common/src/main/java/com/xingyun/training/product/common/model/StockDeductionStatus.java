package com.xingyun.training.product.common.model;

/** 库存请求状态，回补成功后禁止再次执行原扣减。 */
public enum StockDeductionStatus {
    DEDUCTED,
    RESTORED
}
