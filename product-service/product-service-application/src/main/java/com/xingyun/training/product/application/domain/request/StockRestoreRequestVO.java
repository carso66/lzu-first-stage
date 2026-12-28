package com.xingyun.training.product.application.domain.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 全量回补请求，引用此前成功扣减的编号。 */
@Data
public class StockRestoreRequestVO {
    @NotNull
    @Min(1)
    private Integer quantity;
    @NotBlank
    @Size(max = 128)
    @Pattern(regexp = "[A-Za-z0-9_-]+")
    private String deductRequestId;
}
