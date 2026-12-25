package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * orders 单表空 Mapper，条件和聚合组装在仓储实现中处理。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper
public interface OrderMapper extends BaseMapper<OrderPO> {
}
