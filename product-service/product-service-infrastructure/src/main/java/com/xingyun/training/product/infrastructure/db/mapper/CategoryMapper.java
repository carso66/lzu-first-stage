package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.apache.ibatis.annotations.Mapper;

/** category 单表 Mapper。 */
@Mapper
public interface CategoryMapper extends BaseMapper<CategoryPO> {
}
