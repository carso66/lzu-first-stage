package com.xingyun.training.product.domain.aggregate.product.valueobject;

/**
 * <p> @description 商品域用于校验卖家资格的资料快照。
 *
 * @param accountId 卖家关联的账号 ID
 * @param status 卖家的启用状态
 * @author : 李松岩
 * @date : 2026-12-21
 **/
public record SellerInfo(Long accountId, Integer status) {
}
