package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品主表的 MyBatis-Plus 入口；保持空接口，不联表查询。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductPO> {
}
