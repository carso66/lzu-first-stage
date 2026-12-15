package com.xingyun.training.product.client.response;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品响应：SPU 基础信息 + 属性值 + 全部 SKU。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductResponse {

    /** 商品 id */
    private Long id;
    /** 商品名称 */
    private String name;
    /** 所属类目 id */
    private Long categoryId;
    /** 状态码：DRAFT / ON / OFF */
    private String status;
    /** 商品属性值 */
    private Map<String, String> attributes;
    /** SKU 列表 */
    private List<SkuResponse> skus;
}
