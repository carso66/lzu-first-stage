package com.xingyun.training.product.domain.aggregate.attribute.repository;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性模板仓储接口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface AttributeTemplateRepository {

    /** 按主键查询属性模板。 */
    Optional<AttributeTemplate> findById(Long id);

    /** 查询所有属性模板。无数据时返回空列表。 */
    List<AttributeTemplate> findAll();

    /** 查询指定类目的属性模板。无数据时返回空列表。 */
    List<AttributeTemplate> listByCategoryId(Long categoryId);

    /** 判断指定类目下是否已有同名模板。 */
    boolean existsByCategoryIdAndName(Long categoryId, String name);

    /** 新增属性模板，返回已回填主键的模板。 */
    AttributeTemplate save(AttributeTemplate template);
}
