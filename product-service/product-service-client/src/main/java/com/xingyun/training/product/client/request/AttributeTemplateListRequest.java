package com.xingyun.training.product.client.request;

import lombok.Data;

/**
 * <p> @description 属性池列表查询请求。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class AttributeTemplateListRequest {

    /** 属性名关键字，模糊匹配，可空 */
    private String keyword;
}
