package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * 商品能力组合返回的信息；status 使用 Pay 归一后的可售语义。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Data
public class SkuInfo {
    /** SKU 响应的 id。 */
    private Long skuId;
    /** SKU 响应的 productId。 */
    private Long productId;
    /** 所属商品详情的 name，用于订单名称快照。 */
    private String productName;
    /** SKU 当前正整数分价，Long 类型，不接收客户端金额。 */
    private Long price;
    /** 当前库存，仅供预检，实际以编号扣减结果为准。 */
    private Integer stock;
    /** 归一后1表示商品ON且SKU启用，0表示不可售；不是直接复制SKU状态。 */
    private Integer status;
}
