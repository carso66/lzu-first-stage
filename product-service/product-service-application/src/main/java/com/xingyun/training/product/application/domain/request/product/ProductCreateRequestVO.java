package com.xingyun.training.product.application.domain.request.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 商品发布 HTTP 参数，不接受卖家归属和初始商品状态；默认值由领域规则决定。 */
@Data
@Schema(description = "商品发布请求")
public class ProductCreateRequestVO {
    /** 名称长度按去首尾空格后检查，避免原始长度误拒绝。 */
    @NotBlank(message = "商品名不能为空")
    @Schema(description = "商品名称，去首尾空格后1～128字符", example = " 纯棉T恤 ")
    private String name;

    /** 直接所属类目，不自动继承父类目的属性模板。 */
    @NotNull(message = "类目不能为空")
    @Positive(message = "类目编号必须为正数")
    @Schema(description = "已存在且启用的直接类目编号", example = "10")
    private Long categoryId;

    /** 属性是对象而非数据库 JSON 字符串；只检查直接模板的必填项。 */
    @Schema(description = "属性名到属性值的映射；必填项非空，不增加选项成员校验", example = "{\"面料\":\"棉\"}")
    private Map<String, String> attributes;

    /** 逐项级联校验，禁止空列表和 null 规格，不静默丢弃坏规格。 */
    @Valid
    @NotEmpty(message = "至少一个 SKU")
    @Schema(description = "全部规格数据均须合法，且至少一个启用")
    private List<@NotNull(message = "SKU 不能为空") SkuRequestVO> skus;
}
