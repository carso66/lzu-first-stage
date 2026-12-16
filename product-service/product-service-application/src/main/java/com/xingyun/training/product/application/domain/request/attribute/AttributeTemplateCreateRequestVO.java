package com.xingyun.training.product.application.domain.request.attribute;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

/**
 * <p> @description 新增属性 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class AttributeTemplateCreateRequestVO {

    /** 属性名，属性池内唯一 */
    @NotBlank(message = "属性名不能为空")
    private String name;

    /** 可选值列表 */
    private List<String> options;

    /** 是否参与 SKU 规格展开 */
    private Boolean skuDimension;
}