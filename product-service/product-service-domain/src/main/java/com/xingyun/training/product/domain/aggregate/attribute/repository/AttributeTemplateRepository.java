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
    /** 按模板编号查询，不存在时返回 Optional.empty()。 */
    Optional<AttributeTemplate> findById(Long id);

    /**
     * categoryId 为 null 时查询全部，否则按所属类目精确筛选；按 id 升序返回。
     * 没有匹配模板返回空列表，不因所属类目没有模板而抛出不存在异常。
     */
    List<AttributeTemplate> listByCategoryId(Long categoryId);

    /** 仅用于新增，保存后回填数据库生成的编号及仓储管理的时间、初始版本。 */
    AttributeTemplate save(AttributeTemplate template);

    /** 检查同一类目下的规范化属性名是否已存在，不检查其他类目的同名模板。 */
    boolean existsByCategoryIdAndName(Long categoryId, String name);
}
