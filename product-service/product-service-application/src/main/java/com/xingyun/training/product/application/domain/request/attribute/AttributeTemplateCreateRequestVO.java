package com.xingyun.training.product.application.domain.request.attribute;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 新增属性模板 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class AttributeTemplateCreateRequestVO {

    /** 所属类目 ID。 */
    @NotNull(message = "类目不能为空")
    private Long categoryId;

    /** 名称。 */
    @NotBlank(message = "属性名不能为空")
    private String name;

    /** 可选属性值。 */
    private List<String> options;

    /** 是否参与规格区分。 */
    private Boolean skuDimension;

    /** 是否必填。 */
    private Boolean required;
}
