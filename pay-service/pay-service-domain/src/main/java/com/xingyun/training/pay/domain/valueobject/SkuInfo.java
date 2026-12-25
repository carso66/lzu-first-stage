package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * 商品域返回的 SKU 信息快照。
 * <p>W3 本轮第 6 步明确商品名称、单位和可售状态的含义。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
@Data
public class SkuInfo {
    /** W3 本轮第 8 步新增，商品域确认的可售状态。 */
    public static final int SALEABLE = 1;

    /** 商品域确认的不可售状态。 */
    public static final int NOT_SALEABLE = 0;

    /** 商品域 SKU ID。 */
    private Long skuId;
    /** SKU 所属商品的 ID。 */
    private Long productId;
    /** 通过商品详情取得的商品名称。 */
    private String productName;
    /** 商品域返回的规格单价，单位为分。 */
    private Long price;
    /** 查询时的库存数量，扣减结果以商品域写入响应为准。 */
    private Integer stock;
    /** 综合商品上架和 SKU 启用后的状态，1 表示可售，0 表示不可售。 */
    private Integer status;
}
