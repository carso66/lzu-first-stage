package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品数据库操作接口。
 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductPO> {
}