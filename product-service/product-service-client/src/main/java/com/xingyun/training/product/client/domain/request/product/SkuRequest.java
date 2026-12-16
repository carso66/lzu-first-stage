package com.xingyun.training.product.client.domain.request.product;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 商品规格请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class SkuRequest {

    /** 规格描述。 */
    private String spec;

    /** 规格单价，单位为分。 */
    @NotNull(message = "价格不能为空")
    @Min(value = 1, message = "价格至少 1 分")
    private Long price;

    /** 库存件数。 */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
}
