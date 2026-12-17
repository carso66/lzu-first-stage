package com.xingyun.training.product.client.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class ProductCreateRequest {
    @NotBlank(message = "商品名不能为空")
    private String name;
    @NotNull(message = "类目不能为空")
    private Long categoryId;

    /** 卖家档案 ID，用于后续核对其所属的登录账号。 */
    @NotNull(message = "卖家 ID 不能为空")
    @Positive(message = "卖家 ID 必须大于 0")
    private Long sellerId;

    /** 商品填写的属性值，键为属性名称。 */
    private Map<String, String> attributes;
    @NotEmpty(message = "至少一个 SKU")
    private List<@NotNull(message = "SKU 不能为空") @Valid SkuRequest> skus;
}
