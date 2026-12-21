package com.xingyun.training.product.application.domain.request.product;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.xingyun.training.product.application.config.StrictIntegerDeserializer;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 扣减库存 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class StockDeductRequestVO {

    /** 本次扣减件数。 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    @JsonDeserialize(using = StrictIntegerDeserializer.class)
    private Integer quantity;
}
