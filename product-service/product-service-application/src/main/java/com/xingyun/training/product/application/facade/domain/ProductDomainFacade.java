package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

/**
 * 商品单聚合能力，统一组合主表和内部 SKU 的仓储端口。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public interface ProductDomainFacade {
    /** 保存主表并逐条回填 productId 后保存全部 SKU，必须由外层事务 Cmd 调用。 */
    Product create(Product product);

    /** 主表不存在报 4101；存在则一次读取全部 SKU 组装完整聚合。 */
    Product getById(Long id);

    /** 调用方可写事务内锁定商品并返回主表；不存在报4101，暂不加载SKU以便先检查归属。 */
    Product getByIdForUpdate(Long id);

    /** 按正编号读取单个SKU，不存在4201；不加载其他SKU。 */
    Sku getSkuById(Long skuId);

    /** 普通读取SKU所属商品主表，缺失或错关联500，不加载完整规格。 */
    Product getSkuProduct(Sku sku);

    /** 外层可写事务内锁定SKU所属商品；关系损坏500，锁直至外层提交/回滚。 */
    Product getSkuProductForUpdate(Sku sku);

    /** 调用方持所属商品锁，条件更新零行报4202，不静默返回false。 */
    void deductStock(Long skuId, int quantity);

    /** 按已加载商品的编号一次装入全部SKU，不重新读取主表或跨聚合数据。 */
    void loadSkus(Product product);

    /** 只写指定商品的状态和必要更新时间；身份、归属、规则及持锁事务由Cmd负责。 */
    void updateStatus(Long id, ProductStatus status);

    /** 主表分页后仅对本页商品一次批量加载全部SKU，保留total和顺序；空页不查SKU。 */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
}
