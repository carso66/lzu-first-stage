package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 属性模板数据库操作接口。
 */
@Mapper
public interface AttributeTemplateMapper
        extends BaseMapper<AttributeTemplatePO> {
}