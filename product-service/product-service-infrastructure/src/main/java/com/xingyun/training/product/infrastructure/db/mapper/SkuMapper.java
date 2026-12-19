package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p> @description SKU 表 Mapper，含带商品状态谓词的条件更新扣库存 SQL。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuMapper extends BaseMapper<SkuPO> {

    /**
     * 条件更新扣减库存：同一条 UPDATE 原子判定 SKU 启用、所属商品 ON、库存充足。
     *
     * @return 影响行数，&gt; 0 表示扣减成功
     */
    @Update("UPDATE sku SET stock = stock - #{quantity}, updated_at = #{now} "
            + "WHERE id = #{skuId} AND stock >= #{quantity} AND status = 1 "
            + "AND EXISTS (SELECT 1 FROM product p WHERE p.id = sku.product_id AND p.status = 'ON')")
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") int quantity, @Param("now") long now);
}
