package com.xingyun.training.user.domain.aggregate.buyer.repository;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 买家仓储接口：按聚合读写。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface BuyerRepository {

    /**
     * 按买家 id 查询买家聚合。
     */
    Optional<Buyer> findById(Long id);

    /**
     * 按关联账号 id 查询买家聚合。
     */
    Optional<Buyer> findByAccountId(Long accountId);

    /**
     * 按关键字和状态分页查询买家聚合。
     */
    PageResult<Buyer> page(int page, int size, String keyword, Integer status);

    /**
     * 新增保存买家聚合（仅用于新建持久化，禁止整对象覆盖更新；更新请使用 update / updateStatus）。
     */
    Buyer save(Buyer buyer);

    /**
     * 按字段差异局部更新买家聚合（仅写入 consumer 修改后的变化字段）。
     */
    void update(Long id, Consumer<Buyer> consumer);

    /**
     * 按预期版本更新买家状态，返回影响行数。
     */
    int updateStatus(Long id, UserStatusEnum status, Integer expectedVersion);
}
