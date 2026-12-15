package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p> @description 发布商品请求：SPU 基础信息 + 至少 1 个 SKU；发布后状态为 DRAFT。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class ProductCreateRequest {

    /** 商品名称 */
    @NotBlank(message = "商品名不能为空")
    private String name;
    /** 所属类目 id，必须存在且启用 */
    @NotNull(message = "类目不能为空")
    private Long categoryId;
    /** 商品属性值（属性名 -> 属性值），须覆盖该类目下所有必填属性 */
    private Map<String, String> attributes;
    /** 销售规格列表，至少 1 个 */
    @NotEmpty(message = "至少一个 SKU")
    private List<SkuRequest> skus;
}
