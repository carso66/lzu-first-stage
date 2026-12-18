package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SKU数据库操作接口。
 */
@Mapper
public interface SkuMapper extends BaseMapper<SkuPO> {
}