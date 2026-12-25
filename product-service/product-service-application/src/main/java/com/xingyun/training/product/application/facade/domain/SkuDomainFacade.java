package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;

import java.util.Optional;

/**
 * <p> @description SKU 领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuDomainFacade {

    /** 按 id 查 SKU，不存在抛 SKU_NOT_FOUND(4201)。 */
    Sku getById(Long id);

    /** 扣库存：先判存在(4201)，再条件更新，影响行数 0 抛 STOCK_NOT_ENOUGH(4202)。 */
    boolean deductStock(Long skuId, int quantity);

    /** 扣库存并写一条扣减记录；记录由上层构造，领域层不依赖登录上下文。 */
    boolean deductStock(Long skuId, int quantity, SkuDeductRecord record);

    /** 按业务扣减编号查记录。 */
    Optional<SkuDeductRecord> findDeductRecord(String deductRequestId);

    /** 回补库存：仅做库存增加，不存在抛 SKU_NOT_FOUND(4201)。 */
    boolean restoreStock(Long skuId, int quantity);

    /** 幂等回补：条件更新记录状态，成功后再增加库存；记录已处理则直接返回。 */
    boolean restoreStock(Long skuId, int quantity, SkuDeductRecord record);
}
