package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 新增属性请求（属性池）：属性不直接属于某个类目，挂载关系另走类目接口。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class AttributeTemplateCreateRequest {

    /** 属性名，属性池内唯一 */
    @NotBlank(message = "属性名不能为空")
    private String name;
    /** 可选值列表 */
    private List<String> options;
    /** 是否参与 SKU 规格展开 */
    private Boolean skuDimension;
}
