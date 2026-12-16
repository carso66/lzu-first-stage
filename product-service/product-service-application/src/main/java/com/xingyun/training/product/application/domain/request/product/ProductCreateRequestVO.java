package com.xingyun.training.product.application.domain.request.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 发布商品 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductCreateRequestVO {

    /** 商品名称 */
    @NotBlank(message = "商品名不能为空")
    private String name;

    /** 所属类目 id */
    @NotNull(message = "类目不能为空")
    private Long categoryId;

    /** 商品属性值（属性名 -> 属性值） */
    private Map<String, String> attributes;

    /** 销售规格列表，至少 1 个 */
    @NotEmpty(message = "至少一个 SKU")
    private List<SkuRequestVO> skus;
}