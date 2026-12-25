package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * <p> @description SKU 值对象：跨域返回的只读信息。
 *
 * 字段按商品域真实 {@code SkuResponse} 校正（第 1 步，P2）：
 * id→skuId、productId、spec、price、stock、status、productStatus、sellable。
 * 骨架原有的 productName 已移除（真实 SkuResponse 没有该字段，商品名由 D02-A 的
 * {@link ProductInfo} 单独提供）。
 * 只读、不缓存；stock 只是查询时的库存快照，不能据此判断最终能否扣减，
 * 以商品域条件扣减的结果为准。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class SkuInfo {
    /** SKU 编号（对应 SkuResponse.id）。 */
    private Long skuId;
    /** 所属商品编号。 */
    private Long productId;
    /** 规格描述，原样返回，不解析规格组合。 */
    private String spec;
    /** 单价，整数分，允许 0。 */
    private Long price;
    /** 当前库存快照，允许 0，不代表已预占。 */
    private Integer stock;
    /** SKU 自身启停：1 启用、0 禁用。 */
    private Integer status;
    /** 所属商品状态：DRAFT / ON / OFF。 */
    private String productStatus;
    /**
     * 查询时是否至少可买一件：商品 ON 且 SKU 启用且库存大于 0。
     * 用包装类型 Boolean 是为了解析上游响应时能区分“字段缺失”（缺失按依赖异常处理），
     * 而不是默认成 false。
     */
    private Boolean sellable;
}
