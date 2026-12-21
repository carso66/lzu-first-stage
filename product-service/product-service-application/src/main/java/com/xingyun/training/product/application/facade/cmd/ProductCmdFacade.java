package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;

/**
 * 商品写用例入口，跨聚合及远程身份协作统一放在此层编排。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public interface ProductCmdFacade {
    /** 有效卖家创建草稿，商品及所有规格同一本地事务保存。 */
    ProductResponse create(ProductCreateRequest request);

    /** 本次有效本人卖家持商品行锁，复检直接类目、必填属性和SKU后上架；重复上架仍复检。 */
    void onShelf(Long id);

    /** 本次有效本人卖家持商品行锁下架，草稿可下架，原OFF成功且跳过更新。 */
    void offShelf(Long id);

    /** 内部扣库存：同一事务先锁所属商品，再检查状态并原子扣减；不足/竞争失败4202。 */
    boolean deductStock(Long skuId, StockDeductRequest request);
}
