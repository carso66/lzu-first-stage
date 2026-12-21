package com.xingyun.training.product.common.domain.dto;

import lombok.Data;

/**
 * 商品响应内嵌的规格数据，不复用独立 SKU 接口的 Response 或领域实体。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
public class SkuDTO {
    /** 规格编号。 */
    private Long id;
    /** 所属商品编号。 */
    private Long productId;
    /** 可选规格描述，原样返回。 */
    private String spec;
    /** 精确整数分价格，不使用浮点数。 */
    private Long price;
    /** 当前库存数量。 */
    private Integer stock;
    /** SKU 自身启停状态：1 启用，0 禁用，不代表商品已上架。 */
    private Integer status;
}
