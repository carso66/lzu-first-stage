package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SKU 表 Mapper。
 */
@Mapper
public interface SkuMapper extends BaseMapper<SkuPO> {
}
