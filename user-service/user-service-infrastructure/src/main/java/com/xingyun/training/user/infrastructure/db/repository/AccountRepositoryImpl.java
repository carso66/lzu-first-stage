package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.infrastructure.db.converter.AccountPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import com.xingyun.training.user.infrastructure.db.mapper.AccountMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 账号仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class AccountRepositoryImpl implements AccountRepository {

    private final AccountMapper accountMapper;

    public AccountRepositoryImpl(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    /**
     * 登录/注册校验用：按 account 唯一键查询。
     */
    @Override
    public Optional<Account> findByAccount(String account) {
        AccountPO po = accountMapper.selectOne(new LambdaQueryWrapper<AccountPO>()
                .eq(AccountPO::getAccount, account));
        return Optional.ofNullable(po).map(AccountPOConverter.INSTANCE::toDomain);
    }

    /**
     * 按账号 id 查询账号聚合。
     */
    @Override
    public Optional<Account> findById(Long id) {
        return Optional.ofNullable(accountMapper.selectById(id)).map(AccountPOConverter.INSTANCE::toDomain);
    }

    /**
     * 按账号 id 集合批量查询账号聚合列表。
     */
    @Override
    public List<Account> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return accountMapper.selectBatchIds(ids).stream()
                .map(AccountPOConverter.INSTANCE::toDomain)
                .toList();
    }

    /**
     * 分页：account/name 模糊查询，status 精确过滤。
     */
    @Override
    public PageResult<Account> page(int page, int size, String keyword, Integer status) {
        LambdaQueryWrapper<AccountPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(AccountPO::getAccount, keyword).or().like(AccountPO::getName, keyword));
        }
        if (status != null) {
            wrapper.eq(AccountPO::getStatus, status);
        }
        wrapper.orderByDesc(AccountPO::getId);
        Page<AccountPO> result = accountMapper.selectPage(new Page<>(page, size), wrapper);
        List<Account> list = result.getRecords().stream().map(AccountPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }

    /**
     * 新增保存账号；仅用于新建持久化，更新请走 {@link #update(Long, Consumer)} /
     * {@link #updateStatus(Long, UserStatusEnum, Integer)} / {@link #updatePassword(Long, String, Integer)}，禁止整对象覆盖。
     */
    @Override
    public Account save(Account account) {
        AccountPO po = AccountPOConverter.INSTANCE.toPO(account);
        if (po == null || po.getId() != null) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        accountMapper.insert(po);
        account.setId(po.getId());
        account.getAccountInfo().setAccountId(po.getId());
        account.setCreatedAt(po.getCreatedAt());
        account.setUpdatedAt(po.getUpdatedAt());
        account.setVersion(po.getVersion());
        return account;
    }

    /**
     * 用 consumer 显式指定要更新的字段；先加载领域对象深拷贝，再按字段 diff 局部写回。
     */
    @Override
    public void update(Long id, Consumer<Account> consumer) {
        Account before = findById(id).orElseThrow(() -> new BizException(UserServiceErrorCode.ACCOUNT_NOT_FOUND));
        Account after = AccountPOConverter.INSTANCE.toDomain(AccountPOConverter.INSTANCE.toPO(before));
        consumer.accept(after);

        AccountInfo beforeInfo = before.getAccountInfo();
        AccountInfo afterInfo = after.getAccountInfo();
        AccountPO po = new AccountPO();
        po.setId(id);
        boolean changed = false;
        if (!Objects.equals(beforeInfo.getAccount(), afterInfo.getAccount())) {
            po.setAccount(afterInfo.getAccount());
            changed = true;
        }
        String beforeHash = beforeInfo.getPassword() == null ? null : beforeInfo.getPassword().getHash();
        String afterHash = afterInfo.getPassword() == null ? null : afterInfo.getPassword().getHash();
        if (!Objects.equals(beforeHash, afterHash)) {
            po.setPasswordHash(afterHash);
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getName(), afterInfo.getName())) {
            po.setName(afterInfo.getName());
            changed = true;
        }
        String beforePhone = beforeInfo.getPhone() == null ? null : beforeInfo.getPhone().getValue();
        String afterPhone = afterInfo.getPhone() == null ? null : afterInfo.getPhone().getValue();
        if (!Objects.equals(beforePhone, afterPhone)) {
            po.setPhone(afterPhone);
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getStatus(), afterInfo.getStatus())) {
            po.setStatus(afterInfo.getStatus() == null ? null : afterInfo.getStatus().getCode());
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getRole(), afterInfo.getRole())) {
            po.setRole(afterInfo.getRole() == null ? null : afterInfo.getRole().name());
            changed = true;
        }
        if (!changed) {
            return;
        }
        if (updateAtVersion(po, before.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /**
     * 按预期版本更新状态，返回影响行数。
     */
    @Override
    public int updateStatus(Long id, UserStatusEnum status, Integer expectedVersion) {
        AccountPO po = new AccountPO();
        po.setId(id);
        po.setStatus(status.getCode());
        return updateAtVersion(po, expectedVersion);
    }

    /**
     * 按预期版本更新密码哈希，返回影响行数。
     */
    @Override
    public int updatePassword(Long id, String passwordHash, Integer expectedVersion) {
        AccountPO po = new AccountPO();
        po.setId(id);
        po.setPasswordHash(passwordHash);
        return updateAtVersion(po, expectedVersion);
    }

    /**
     * 判断指定登录账号是否已存在。
     */
    @Override
    public boolean existsByAccount(String account) {
        return accountMapper.selectCount(new LambdaQueryWrapper<AccountPO>()
                .eq(AccountPO::getAccount, account)) > 0;
    }

    private int updateAtVersion(AccountPO changes, Integer expectedVersion) {
        changes.setUpdatedAt(System.currentTimeMillis());
        LambdaUpdateWrapper<AccountPO> condition = new LambdaUpdateWrapper<AccountPO>()
                .eq(AccountPO::getId, changes.getId())
                .eq(AccountPO::getVersion, expectedVersion)
                .setSql("version = version + 1");
        return accountMapper.update(changes, condition);
    }
}
