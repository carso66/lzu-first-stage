package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;

import java.util.Collection;
import java.util.Map;

/**
 * <p> @description 商品查询及单 SKU 库存扣减、回补能力，由 infrastructure-port 适配商品服务。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface ProductAbility extends AbilityProviderAware {

    /**
     * 查询规格及所属商品，按规格 ID 返回完整资料，请求内复用相同商品的详情查询。
     * 空输入返回空 Map，不存在的规格或商品抛出 PARAM_ERROR，调用失败或响应异常抛出 INTERNAL_ERROR。
     */
    Map<Long, SkuInfo> getSkus(Collection<Long> skuIds);

    /**
     * 按唯一扣减编号扣减单个 SKU 的指定正数数量，仅在确认扣减成功时正常返回。
     * 商品服务因库存条件拒绝扣减时抛出 STOCK_NOT_ENOUGH。
     * 调用失败或结果未知时抛出 INTERNAL_ERROR，禁止自动重试。
     */
    void deductStock(Long skuId, Integer quantity, String deductRequestId);

    /**
     * 使用原扣减编号和原数量全量回补单个 SKU，仅在确认回补成功时正常返回。
     * 调用失败或结果未知时抛出 INTERNAL_ERROR，禁止自动重试。
     */
    void restoreStock(Long skuId, Integer quantity, String deductRequestId);
}
