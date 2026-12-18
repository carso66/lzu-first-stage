package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SkuMapper extends BaseMapper<SkuPO> {
    @Update("UPDATE sku SET stock = stock - #{quantity}, updated_at = #{updatedAt} " +
            "WHERE id = #{skuId} AND stock >= #{quantity} AND status = 1")
    int deductStock(Long skuId, int quantity, long updatedAt);
}
