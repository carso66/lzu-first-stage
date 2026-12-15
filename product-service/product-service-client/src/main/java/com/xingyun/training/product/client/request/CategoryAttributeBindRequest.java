package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 类目-属性绑定项：必填性与排序属于「类目对该属性的使用方式」。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributeBindRequest {

    /** 属性 id */
    @NotNull(message = "属性 id 不能为空")
    private Long attributeId;
    /** 该类目下是否必填 */
    private Boolean required;
    /** 该类目下展示顺序 */
    private Integer sort;
}
