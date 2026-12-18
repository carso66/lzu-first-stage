package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.apache.ibatis.annotations.Mapper;

/** product 单表 Mapper。 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductPO> {
}
