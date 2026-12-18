package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;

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
    AttributeTemplate save(AttributeTemplate template);
    boolean existsName(Long categoryId, String name);
}
