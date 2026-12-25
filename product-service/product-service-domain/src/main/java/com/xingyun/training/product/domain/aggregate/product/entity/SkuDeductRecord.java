package com.xingyun.training.product.domain.aggregate.product.entity;

import lombok.Data;

/**
 * <p> @description 轻量扣减记录：用于买家补偿回补的幂等控制。
 *
 * @author : 训练项目组
 * @date : 2026-12-24
 **/
@Data
public class SkuDeductRecord {
    public static final String STATUS_DEDUCTED = "DEDUCTED";
    public static final String STATUS_RESTORED = "RESTORED";

    private Long id;
    private String deductRequestId;
    private Long skuId;
    private Integer quantity;
    private Long buyerId;
    private Long accountId;
    private String status;
    private Long createdAt;
    private Long updatedAt;
}