package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;

/** 模板单聚合能力，不查询其他聚合，也不接收 client Request 或 HTTP VO。 */
public interface AttributeTemplateDomainFacade {
    /** 对领域规则已构造的新增模板进行同类目查重，再转交仓储保存。 */
    AttributeTemplate create(AttributeTemplate template);

    /** null 查询全部，否则精确筛选所属类目；沿用仓储的 id 升序和空列表契约。 */
    List<AttributeTemplate> listByCategoryId(Long categoryId);
}
