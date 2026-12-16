package com.xingyun.training.product.application.domain.response.attribute;

import lombok.Data;

import java.util.List;

/**
 * <p> @description 属性模板 HTTP 响应。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class AttributeTemplateResponseVO {

    /** 主键。 */
    private Long id;

    /** 所属类目 ID。 */
    private Long categoryId;

    /** 名称。 */
    private String name;

    /** 可选属性值。 */
    private List<String> options;

    /** 是否参与规格区分。 */
    private Boolean skuDimension;

    /** 是否必填。 */
    private Boolean required;
}
