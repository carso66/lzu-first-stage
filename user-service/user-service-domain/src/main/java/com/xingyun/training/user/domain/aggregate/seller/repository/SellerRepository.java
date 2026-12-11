package com.xingyun.training.user.domain.aggregate.seller.repository;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 卖家仓储接口：按聚合读写。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SellerRepository {

    /**
     * 按卖家 id 查询卖家聚合。
     */
    Optional<Seller> findById(Long id);

    /**
     * 按关联账号 id 查询卖家聚合。
     */
    Optional<Seller> findByAccountId(Long accountId);

    /**
     * 按关键字和状态分页查询卖家聚合。
     */
    PageResult<Seller> page(int page, int size, String keyword, Integer status);

    /**
     * 新增保存卖家聚合（仅用于新建持久化，禁止整对象覆盖更新；更新请使用 update / updateStatus）。
     */
    Seller save(Seller seller);

    /**
     * 按字段差异局部更新卖家聚合（仅写入 consumer 修改后的变化字段）。
     */
    void update(Long id, Consumer<Seller> consumer);

    /**
     * 按预期版本更新卖家状态，返回影响行数。
     */
    int updateStatus(Long id, UserStatusEnum status, Integer expectedVersion);
}
