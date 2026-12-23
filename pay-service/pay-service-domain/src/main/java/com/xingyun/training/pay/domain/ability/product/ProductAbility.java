package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;

import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.StockItem;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * <p> @description 商品查询、整批库存扣减和幂等回补的外部能力，由 infrastructure-port 适配商品服务。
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
     * 按原订单号和完整购买清单整批扣减，整批成功或整批失败，同一订单不得重复扣减。
     * 仅确认成功时正常返回，明确库存不足抛出 STOCK_NOT_ENOUGH。
     * 结果未知或调用失败抛出 INTERNAL_ERROR，禁止自动重试或以单项循环替代整批操作。
     */
    void deductStock(String orderNo, List<StockItem> items);

    /**
     * 按原订单号幂等退还实际扣减的全部库存，重复调用不得重复增加库存。
     * 仅确认已回补时正常返回，失败或结果未知抛出 INTERNAL_ERROR，禁止自动重试。
     */
    void restoreStock(String orderNo);
}
