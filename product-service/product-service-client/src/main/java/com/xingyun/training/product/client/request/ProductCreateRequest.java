package com.xingyun.training.product.client.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 发布商品请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductCreateRequest {
    @NotBlank(message = "商品名不能为空")
    private String name;
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    private Map<String, String> attributes;
    @NotEmpty(message = "至少一个 SKU")
    private List<@NotNull(message = "SKU 不能为空") @Valid SkuRequest> skus;
}
