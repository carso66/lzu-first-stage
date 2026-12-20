package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SKU 单表的 MyBatis-Plus 入口；不在 Mapper 中组合商品或访问用户库。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Mapper
public interface SkuMapper extends BaseMapper<SkuPO> {
}
