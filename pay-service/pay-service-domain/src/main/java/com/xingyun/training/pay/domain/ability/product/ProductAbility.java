package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;

/**
 * 商品域能力端口。
 * <p>W3 本轮第 6 步明确 SKU 快照来源和扣减结果的含义。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
public interface ProductAbility {
    /**
     * 读取 SKU 的价格、库存和可售状态，按所属商品 ID 补充商品名称。
     *
     * @param skuId 商品域 SKU ID
     * @return 用于下单校验和生成快照的 SKU 信息
     */
    SkuInfo getSku(Long skuId);

    /**
     * 请求商品域原子扣减库存，并发扣减由商品域保证。
     * <p>规格不存在、明确不可售、调用失败或扣减结果未知时，保留各自的异常语义。
     *
     * @param skuId 要扣减库存的 SKU ID
     * @param quantity 购买数量，须大于零
     * @return {@code true} 表示上游确认已完成扣减
     * @throws BizException 明确缺货时为 {@code STOCK_NOT_ENOUGH}，明确不存在或不可售时为 {@code PARAM_ERROR}
     * @throws StockDeductionUnknownException 上游写入结果无法确认时
     */
    boolean deductStock(Long skuId, int quantity);
}
