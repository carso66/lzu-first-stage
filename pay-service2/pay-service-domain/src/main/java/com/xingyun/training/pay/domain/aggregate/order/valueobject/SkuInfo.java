package com.xingyun.training.pay.domain.aggregate.order.valueobject;

import lombok.Data;

/**
 * <p> @description 支付域规格只读信息，由规格及商品详情组合。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class SkuInfo {

    /** 所属商品处于上架状态。 */
    public static final int PRODUCT_ON_SHELF = 1;
    /** 所属商品处于草稿或已下架状态。 */
    public static final int PRODUCT_NOT_ON_SHELF = 0;

    /** 商品规格 ID */
    private Long skuId;
    /** 所属商品 ID */
    private Long productId;
    /** 商品名称，用于生成快照 */
    private String productName;
    /** 服务端实时单价，单位分 */
    private Long price;
    /** 预查可用库存，实际扣减以商品服务为准 */
    private Integer stock;
    /** 规格启用状态 */
    private Integer status;
    /** 所属商品的上架状态 */
    private Integer productStatus;
}
