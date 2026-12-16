package com.xingyun.training.product.application.domain.response.category;

import lombok.Data;
import java.util.List;

/**
 * <p> @description 类目已挂载属性 HTTP 出参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributeResponseVO {

    /** 属性 id */
    private Long attributeId;

    /** 属性名（来自属性池） */
    private String attributeName;

    /** 可选值列表（来自属性池） */
    private List<String> options;

    /** 是否参与 SKU 规格展开 */
    private Boolean skuDimension;

    /** 该类目下是否必填 */
    private Boolean required;

    /** 该类目下展示顺序 */
    private Integer sort;
}