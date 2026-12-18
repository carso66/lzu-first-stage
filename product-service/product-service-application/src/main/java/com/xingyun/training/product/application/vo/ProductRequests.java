package com.xingyun.training.product.application.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** HTTP 请求字段及其格式校验。商品规则由应用用例和领域模型校验。 */
public final class ProductRequests {
    private ProductRequests() {
    }

    public record CreateCategory(@PositiveOrZero Long parentId, @NotBlank @Size(max = 64) String name,
                                 Integer sort, @Min(0) @Max(1) Integer status) {
    }

    public record UpdateCategory(@PositiveOrZero Long parentId, @Size(max = 64) String name,
                                 Integer sort, @Min(0) @Max(1) Integer status) {
    }

    public record CreateTemplate(@NotNull @Positive Long categoryId, @NotBlank @Size(max = 64) String name,
                                 List<String> options, Boolean skuDimension, Boolean required) {
    }

    public record CreateProduct(@NotBlank @Size(max = 128) String name, @NotNull @Positive Long categoryId,
                                @NotNull @Positive Long sellerId, Map<String, String> attributes,
                                @NotEmpty List<@NotNull @Valid Sku> skus) {
    }

    public record Sku(@NotBlank @Size(max = 128) String spec, @NotNull @Positive Long price,
                      @NotNull @PositiveOrZero Integer stock, @Min(0) @Max(1) Integer status) {
    }

    public record DeductStock(@NotNull @Positive Integer quantity) {
    }
}
