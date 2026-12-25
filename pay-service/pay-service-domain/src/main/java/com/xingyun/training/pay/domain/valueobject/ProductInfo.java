package com.xingyun.training.pay.domain.valueobject;

import lombok.Data;

/**
 * <p> @description 商品跨域只读值对象（D02-A 新增）。
 *
 * 来自商品域 {@code ProductFacade.detail(productId)}，只用于取商品名称做订单快照；
 * 只读、不缓存，不把商品域对象直接带进领域模型。
 *
 * @author : 训练项目组
 * @date : 2026-12-23
 **/
@Data
public class ProductInfo {
    /** 商品编号（对应 ProductResponse.id）。 */
    private Long productId;
    /** 商品名称（对应 ProductResponse.name，只存 name、不拼接 spec）。 */
    private String name;
}
