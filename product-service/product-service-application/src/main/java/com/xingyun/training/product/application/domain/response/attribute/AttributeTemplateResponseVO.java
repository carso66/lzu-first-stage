package com.xingyun.training.product.application.domain.response.attribute;

import lombok.Data;
import java.util.List;

/**
 * <p> @description 属性池 HTTP 出参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class AttributeTemplateResponseVO {

    /** 属性 id */
    private Long id;

    /** 属性名 */
    private String name;

    /** 可选值列表 */
    private List<String> options;

    /** 是否参与 SKU 规格展开 */
    private Boolean skuDimension;
}