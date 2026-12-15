package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.Collection;
import java.util.List;

/**
 * <p> @description 属性池领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateDomainFacade {

    /**
     * 创建属性并持久化（属性池内名称唯一）。
     */
    AttributeTemplate create(AttributeTemplate template);

    /**
     * 按 id 查询属性，不存在抛资源不存在异常。
     */
    AttributeTemplate getById(Long id);

    /**
     * 按 id 集合批量查询属性（跨聚合校验与 enrich 用，1 次 IN 查询）。
     */
    List<AttributeTemplate> findByIds(Collection<Long> ids);

    /**
     * 属性池列表，keyword 为空返回全部。
     */
    List<AttributeTemplate> list(String keyword);
}
