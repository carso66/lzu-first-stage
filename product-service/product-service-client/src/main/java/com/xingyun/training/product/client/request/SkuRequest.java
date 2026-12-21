package com.xingyun.training.product.client.request;

import com.xingyun.training.product.common.domain.constants.ProductConstants;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class SkuRequest {
    /** 可选规格描述，仅检查长度，不解析或自动生成组合。 */
    @Size(max = ProductConstants.MAX_SPEC_LENGTH, message = "规格描述过长")
    private String spec;
    /** 非空非负整数分，零价允许。 */
    @NotNull(message = "价格不能为空")
    @Min(value = 0, message = "价格不能为负")
    private Long price;
    /** 非空非负库存，零库存允许。 */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
    /** 未传默认启用；只允许 0/1，应用层必须通过领域服务严格解释。 */
    private Integer status;
}
