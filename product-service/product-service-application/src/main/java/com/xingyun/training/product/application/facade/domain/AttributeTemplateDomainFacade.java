package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;

import java.util.List;

/**
 * <p> @description 属性模板领域门面：只操作 AttributeTemplate 聚合。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateDomainFacade {

    /** 创建属性模板（同一类目下属性名唯一）。 */
    AttributeTemplate create(Long categoryId, String name, List<String> options,
                             Boolean skuDimension, Boolean required);

    /** 按类目查询（categoryId 为空则查询全部）。 */
    List<AttributeTemplate> list(Long categoryId);

    /** 按类目查询全部模板（发布/上架校验用）。 */
    List<AttributeTemplate> listByCategory(Long categoryId);
}
