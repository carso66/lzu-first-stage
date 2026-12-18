package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p> @description SKU 表 Mapper，含条件更新扣库存 SQL。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuMapper extends BaseMapper<SkuPO> {

    /**
     * 条件更新扣减库存：利用 WHERE stock &gt;= quantity 原子校验并扣减，避免超卖。
     *
     * @return 影响行数，&gt; 0 表示扣减成功
     */
    @Update("UPDATE sku SET stock = stock - #{quantity}, updated_at = #{now} "
            + "WHERE id = #{skuId} AND stock >= #{quantity} AND status = 1")
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") int quantity, @Param("now") long now);
}
