package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 类目-属性绑定项 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributeBindVO {

    /** 属性 id */
    @NotNull(message = "属性 id 不能为空")
    private Long attributeId;

    /** 该类目下是否必填 */
    private Boolean required;

    /** 该类目下展示顺序 */
    private Integer sort;
}