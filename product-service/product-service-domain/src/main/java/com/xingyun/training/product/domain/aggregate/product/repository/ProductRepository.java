package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductRepository {
    /** 只读取商品主表；完整 SKU 由商品领域门面统一补齐。 */
    Optional<Product> findById(Long id);
    /**
     * 在调用方已开启的可写本地事务中，锁定指定商品行并读取最新主表快照。
     * 锁持有至该事务提交/回滚；本方法不自行开启独立事务，不加载SKU或跨聚合数据。
     * 所有上下架与后续扣减关键区须先走此端口，再检查状态并写入，统一商品→SKU顺序。
     *
     * @param id 正整数商品编号
     * @return 存在时返回主表快照，不存在返回empty；不承诺为不存在的记录加业务锁
     */
    Optional<Product> findByIdForUpdate(Long id);
    /**
     * 仅查询商品主表，关键词/状态/直接类目可组合筛选，按编号倒序。
     * page须为正，size为1～100；categoryId可不传，传入须为正。
     * 不存在的正类目编号返回空分页，不查类目表，也不自动查询子孙类目。
     * 超出末页保留真实total并返回空list；SKU由外层根据本页商品编号批量加载。
     */
    PageResult<Product> page(int page, int size, String keyword, ProductStatus status, Long categoryId);
    /** 只新增主表并回填主键，不在仓储内部保存 SKU 或覆盖更新整对象。 */
    Product save(Product product);
    /** 只修改状态及更新时间，不覆盖其他字段。 */
    void updateStatus(Long id, ProductStatus status);
}
