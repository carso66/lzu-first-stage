package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.domain.ability.AbilityProviderAware;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;

/**
 * 商品域能力端口：查询 SKU、商品名称快照与扣库存，不依赖商品域 DTO 或 Feign。
 * 只负责取可信数据和映射失败；可售资格、买家资格等业务规则由领域服务判断。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductAbility extends AbilityProviderAware {

    /**
     * 实时查询 SKU，不缓存。上游 404/4201 或 403（SKU 禁用/商品非 ON）→ PARAM_ERROR；
     * 401 → UNAUTHORIZED；其他依赖/协议异常 → DEPENDENCY_UNAVAILABLE。
     * 入参必须为正 Long，由调用方前置校验并以 PARAM_ERROR 拒绝非法值，不得发往上游。
     */
    SkuInfo getSku(Long skuId);

    /**
     * 实时查询商品名称快照（D02-A）；上游 404/4101 → PARAM_ERROR；
     * 401 → UNAUTHORIZED；其他依赖/协议异常 → DEPENDENCY_UNAVAILABLE。
     * 入参必须为正 Long，由调用方前置校验并以 PARAM_ERROR 拒绝非法值，不得发往上游。
     */
    ProductInfo getProduct(Long productId);

    /**
     * 扣减指定数量库存，仅 HTTP 200、code=0、data=true 返回 true。
     * 上游 409/4202 → BizException(STOCK_NOT_ENOUGH)；403/404/4201 → PARAM_ERROR；
     * 401 → UNAUTHORIZED；其他依赖/协议异常（含 data=false）→ DEPENDENCY_UNAVAILABLE；
     * 任何失败都抛异常，不返回 false。
     * skuId 必须为正 Long、quantity 必须大于 0，由调用方前置校验并以 PARAM_ERROR 拒绝非法值，不得发往上游。
     */
    boolean deductStock(Long skuId, int quantity);
}
