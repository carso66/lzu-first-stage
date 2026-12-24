package com.xingyun.training.product.application.domain.request.product;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.xingyun.training.product.application.config.StrictIntegerDeserializer;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * <p> @description 单个 SKU 的库存回补请求。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class StockRestoreRequestVO {

    /** 本次归还的库存件数。 */
    @NotNull(message = "数量不能为空")
    @Positive(message = "数量至少 1")
    @JsonDeserialize(using = StrictIntegerDeserializer.class)
    private Integer quantity;
}
