package com.xingyun.training.product.application.domain.response.attribute;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** 属性模板 HTTP 响应，与客户端 Response 分离，不输出数据库 JSON 文本或内部元数据。 */
@Data
@Schema(description = "属性模板响应")
public class AttributeTemplateResponseVO {
    /** 数据库生成的模板编号。 */
    private Long id;

    /** 模板所属的真实类目编号。 */
    private Long categoryId;

    /** 规范化后的属性名。 */
    private String name;

    /** 可选值数组，未配置时为空列表。 */
    private List<String> options;

    /** 是否规格维度。 */
    private Boolean skuDimension;

    /** 是否必填。 */
    private Boolean required;
}
