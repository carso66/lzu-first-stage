package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板读操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {

    /** 按类目查询属性模板。 */
    @Override
    public List<AttributeTemplateResponse> listAttributeTemplates(Long categoryId) {
        throw new UnsupportedOperationException("待 S2 评审后实现按类目查询属性模板");
    }
}
