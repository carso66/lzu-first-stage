package com.xingyun.training.pay.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * payment 单表空 Mapper，唯一冲突不能在失败事务中吞掉后继续提交。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper
public interface PaymentMapper extends BaseMapper<PaymentPO> {
}
