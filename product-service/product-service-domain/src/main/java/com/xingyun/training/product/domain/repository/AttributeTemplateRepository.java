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

    /** 查询全部属性模板（供列表查询）。 */
    List<AttributeTemplate> findAll();

    /** 同一类目下是否已存在同名属性。 */
    boolean existsByCategoryIdAndName(Long categoryId, String name);

    AttributeTemplate save(AttributeTemplate template);
}
