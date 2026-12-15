package com.xingyun.training.product.domain.aggregate.attribute.repository;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性模板仓储接口（方法签名在第 5 步补齐）；
 * <p> 「某类目挂了哪些属性」属类目聚合的查询能力，由 CategoryRepository 承担。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateRepository {

    Optional<AttributeTemplate> findById(Long id);

    List<AttributeTemplate> findByIds(Collection<Long> ids);

    AttributeTemplate save(AttributeTemplate template);
}
