package com.xingyun.training.product.infrastructure.db.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.apache.ibatis.annotations.Mapper;

/** 属性模板单表操作入口，复用 MyBatis-Plus，不在此编写跨表查询。 */
@Mapper
public interface AttributeTemplateMapper extends BaseMapper<AttributeTemplatePO> {
}
