package com.xingyun.training.product.application.domain.request.attribute;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

/** 属性模板 HTTP 创建参数；只表达输入，不在 VO 填充领域默认值或访问数据库。 */
@Data
@Schema(description = "新增属性模板请求")
public class AttributeTemplateCreateRequestVO {
    /** 所属的真实类目编号，0 不是可挂模板的顶级类目编号。 */
    @NotNull(message = "类目不能为空")
    @Positive(message = "类目编号必须为正整数")
    @Schema(description = "已存在的类目编号；不额外要求类目启用", example = "10")
    private Long categoryId;

    /** 长度在 Cmd/DomainService 按 trim 后检查，不用原始长度误拒绝合法名称。 */
    @NotBlank(message = "属性名不能为空")
    @Schema(description = "属性名，去首尾空格后为1～64字符，同类目不允许重名", example = "颜色")
    private String name;

    /** null 默认空列表；不增加去重、空白成员过滤、选项值匹配或规格组合规则。 */
    @Schema(description = "可选值列表，未传或null默认为空列表", example = "[\"红色\",\"蓝色\"]")
    private List<String> options;

    /** 保留 null 给领域层统一处理，不根据 required 自动推导。 */
    @Schema(description = "是否规格维度，未传或null默认false", example = "true")
    private Boolean skuDimension;

    /** 仅保存必填标记，商品发布时再实现必填属性校验。 */
    @Schema(description = "是否必填，未传或null默认false", example = "true")
    private Boolean required;
}
