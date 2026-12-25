package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.SkuDeductRecordPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SKU 扣减记录表 Mapper。
 */
@Mapper
public interface SkuDeductRecordMapper extends BaseMapper<SkuDeductRecordPO> {
}