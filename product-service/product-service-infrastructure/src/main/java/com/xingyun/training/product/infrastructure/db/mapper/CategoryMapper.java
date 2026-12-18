package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 类目数据库操作入口
 * @author 令小刚
 * @date 2026-12-16
 */
@Mapper
public interface CategoryMapper extends BaseMapper<CategoryPO>{
}
