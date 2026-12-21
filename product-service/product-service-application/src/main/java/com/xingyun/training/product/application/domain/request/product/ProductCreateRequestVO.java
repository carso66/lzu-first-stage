package com.xingyun.training.product.application.domain.request.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 发布商品 HTTP 请求 VO，SKU 列表级联且每个元素非 null。 */
@Data
public class ProductCreateRequestVO {
    @NotBlank(message = "商品名不能为空")
    private String name;
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    private Map<String, String> attributes;
    @NotEmpty(message = "至少一个 SKU")
    private List<@NotNull(message = "SKU 不能为空") @Valid SkuRequestVO> skus;
}
