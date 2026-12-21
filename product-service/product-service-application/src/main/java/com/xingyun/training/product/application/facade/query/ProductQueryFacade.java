package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.common.api.PageResult;

/**
 * 商品只读用例，不复用写用例或远程卖家校验。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public interface ProductQueryFacade {
    /** 返回完整商品与全部规格，不隐藏草稿、下架或禁用规格。 */
    ProductResponse detail(Long id);

    /** 读取单个SKU和所属商品主表，保留不可售规格并组合上下架状态及可售性。 */
    SkuResponse getSku(Long skuId);

    /** 按已确认条件查询完整商品分页，输入校验失败在读取仓储前返回参数错误。 */
    PageResult<ProductResponse> page(ProductPageRequest request);
}
