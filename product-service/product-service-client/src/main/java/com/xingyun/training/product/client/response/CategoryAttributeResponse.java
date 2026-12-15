package com.xingyun.training.product.client.response;

import lombok.Data;

import java.util.List;

/**
 * <p> @description 类目已挂载属性响应：关系字段（必填/排序）+ 属性定义回填（跨聚合 enrich 结果）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributeResponse {

    /** 属性 id */
    private Long attributeId;
    /** 属性名（来自属性池） */
    private String attributeName;
    /** 可选值列表（来自属性池） */
    private List<String> options;
    /** 是否参与 SKU 规格展开（来自属性池） */
    private Boolean skuDimension;
    /** 该类目下是否必填（来自关系） */
    private Boolean required;
    /** 该类目下展示顺序（来自关系） */
    private Integer sort;
}
