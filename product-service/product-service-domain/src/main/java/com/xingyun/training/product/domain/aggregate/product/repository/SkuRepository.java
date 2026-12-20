package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description SKU 仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SkuRepository {

    /** 按规格编号读取，不存在返回空 Optional。 */
    Optional<Sku> findById(Long id);

    /** 一次查询商品的全部规格（含禁用），按编号升序，无结果返回空列表。 */
    List<Sku> findByProductId(Long productId);

    /** 只新增规格并回填主键，所属商品编号必须已由领域门面回填。 */
    Sku save(Sku sku);

    /** 预留数据库原子条件扣减契约，不在内存执行读后减写。 */
    boolean deductStock(Long skuId, int quantity);
}
