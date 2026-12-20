package com.xingyun.training.product.application.domain.request.category;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/** 类目修改的 HTTP 参数，与内部 Request 分开；所有字段均可省略或传 null。 */
@Data
@Schema(description = "类目局部修改参数；空对象表示保持原值，仍需目标存在")
public class CategoryUpdateRequestVO {

    /** null 保持原父节点，0 移到顶级，正数指定启用的父类目。 */
    @Min(value = 0, message = "父类目编号不能为负数")
    @Schema(description = "新父编号；null 不修改，0 移到顶级，正数指定父类目")
    private Long parentId;

    /** 名称去空格后的非空、长度校验统一交给 Cmd，不能先限制原始字符串长度。 */
    @Schema(description = "新名称；null 不修改，去首尾空格后须为1～64字符")
    private String name;

    /** 保留现有整型排序语义，0 和负数都不是省略字段。 */
    @Schema(description = "新排序值；null 不修改，允许0和负数")
    private Integer sort;

    /** @Min/@Max 都允许 null；明确传入时只能是 0 或 1。 */
    @Min(value = 0, message = "状态只允许0或1")
    @Max(value = 1, message = "状态只允许0或1")
    @Schema(description = "新状态；null 不修改，0禁用、1启用，不级联子孙")
    private Integer status;
}
