package com.xingyun.training.product.client.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class ProductCreateRequest {
    /** 商品名称，最大长度按去首尾空格后的名称在应用/领域层检查。 */
    @NotBlank(message = "商品名不能为空")
    private String name;
    /** 直接所属类目；不允许通过请求指定卖家或商品初始状态。 */
    @NotNull(message = "类目不能为空")
    @Positive(message = "类目编号必须为正数")
    private Long categoryId;
    /** 属性名称与字符串值；选填项允许 null，必填规则由直接类目模板决定。 */
    private Map<String, String> attributes;
    /** 逐元素级联校验，拒绝 null 元素；非 HTTP 调用仍有应用/领域前置检查。 */
    @Valid
    @NotEmpty(message = "至少一个 SKU")
    private List<@NotNull(message = "SKU 不能为空") SkuRequest> skus;
}
