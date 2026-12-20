package com.xingyun.training.product.application.domain.response.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/** 商品 HTTP 响应，保持既有六字段 JSON 契约，不泄漏领域实体或持久化元数据。 */
@Data
@Schema(description = "商品完整详情")
public class ProductResponseVO {
    /** 真实商品编号。 */
    private Long id;
    /** 规范化后的商品名称。 */
    private String name;
    /** 直接所属类目编号。 */
    private Long categoryId;
    /** 发布固定 DRAFT，详情保留实际 DRAFT/ON/OFF 状态。 */
    @Schema(description = "商品状态：DRAFT草稿、ON上架、OFF下架")
    private String status;
    /** 属性对象，不是 JSON 文本。 */
    private Map<String, String> attributes;
    /** 全部规格，含禁用和零库存项，空时返回空列表。 */
    private List<SkuVO> skus;
}
