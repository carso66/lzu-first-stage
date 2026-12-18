package com.xingyun.training.product.domain.aggregate.attribute.repository;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性模板仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface AttributeTemplateRepository {
    Optional<AttributeTemplate> findById(Long id);
    List<AttributeTemplate> listByCategoryId(Long categoryId);
    boolean existsByName(Long categoryId, String name, Long excludeId);
    AttributeTemplate save(AttributeTemplate template);
}