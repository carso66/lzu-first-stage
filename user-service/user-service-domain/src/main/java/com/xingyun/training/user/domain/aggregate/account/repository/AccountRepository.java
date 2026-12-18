package com.xingyun.training.user.domain.aggregate.account.repository;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 账号仓储接口：按聚合读写。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface AccountRepository {

    /**
     * 按登录账号查询账号聚合。
     */
    Optional<Account> findByAccount(String account);

    /**
     * 按账号 id 查询账号聚合。
     */
    Optional<Account> findById(Long id);

    /**
     * 按手机号查询账号聚合。
     */
    Optional<Account> findByPhone(String phone);

    /**
     * 按账号 id 集合批量查询账号聚合列表。
     */
    List<Account> findByIds(Collection<Long> ids);

    /**
     * 按关键字和状态分页查询账号聚合。
     */
    PageResult<Account> page(int page, int size, String keyword, Integer status);

    /**
     * 新增保存账号聚合（仅用于新建持久化，禁止整对象覆盖更新；更新请使用 update / updateStatus / updatePassword）。
     */
    Account save(Account account);

    /**
     * 按字段差异局部更新账号聚合（仅写入 consumer 修改后的变化字段）。
     */
    void update(Long id, Consumer<Account> consumer);

    /**
     * 只更新账号启用/禁用状态。
     */
    void updateStatus(Long id, UserStatusEnum status);

    /**
     * 只更新密码 hash，避免整对象覆盖。
     */
    void updatePassword(Long id, String passwordHash);

    /**
     * 判断指定登录账号是否已存在。
     */
    boolean existsByAccount(String account);
}
