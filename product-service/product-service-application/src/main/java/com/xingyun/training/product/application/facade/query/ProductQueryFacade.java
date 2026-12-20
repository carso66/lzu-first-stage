package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;

/**
 * 商品只读用例，不复用写用例或远程卖家校验。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public interface ProductQueryFacade {
    /** 返回完整商品与全部规格，不隐藏草稿、下架或禁用规格。 */
    ProductResponse detail(Long id);
}
