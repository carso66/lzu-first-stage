package com.xingyun.training.product.application.domain.request.attribute;

import lombok.Data;

/**
 * <p> @description 属性池列表 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class AttributeTemplateListRequestVO {

    /** 属性名关键字，模糊匹配，可空 */
    private String keyword;
}