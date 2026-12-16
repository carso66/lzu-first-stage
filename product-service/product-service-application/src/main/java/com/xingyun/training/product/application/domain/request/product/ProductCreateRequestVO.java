package com.xingyun.training.product.application.domain.request.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 发布商品 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class ProductCreateRequestVO {

    /** 名称。 */
    @NotBlank(message = "商品名不能为空")
    private String name;

    /** 所属类目 ID。 */
    @NotNull(message = "类目不能为空")
    private Long categoryId;

    /** 属性名与属性值。 */
    private Map<String, String> attributes;

    /** 销售规格列表。 */
    @NotEmpty(message = "至少一个 SKU")
    @Valid
    private List<@NotNull(message = "SKU 不能为空") SkuRequestVO> skus;
}
