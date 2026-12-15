package com.xingyun.training.product.domain.aggregate.attribute.repository;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性池仓储接口：属性独立于类目，「某类目挂了哪些属性」由 CategoryRepository 承担。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateRepository {

    /**
     * 按 id 查询属性。
     */
    Optional<AttributeTemplate> findById(Long id);

    /**
     * 按 id 集合批量查询（跨聚合 enrich 与存在性校验，固定 1 次 IN 查询）。
     */
    List<AttributeTemplate> findByIds(Collection<Long> ids);

    /**
     * 属性池列表，keyword 为空返回全部。
     */
    List<AttributeTemplate> list(String keyword);

    /**
     * 新增属性并回填主键。
     */
    AttributeTemplate save(AttributeTemplate template);

    /**
     * 属性池内是否已存在同名属性（excludeId 用于修改时排除自身）。
     */
    boolean existsName(String name, Long excludeId);
}
