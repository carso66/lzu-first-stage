package com.xingyun.training.user.application.facade.domain;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;

/**
 * <p> @description 领域门面，编排领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface AccountDomainFacade {

    /** 按登录账号查询账号聚合（不存在返回 null）。 */
    Account getByAccount(String account);

    /** 按手机号查询账号聚合（不存在返回 null）。 */
    Account getByPhone(String phone);

    /** 按账号 id 查询账号聚合（不存在抛 ACCOUNT_NOT_FOUND）。 */
    Account getById(Long id);

    /** 创建并持久化账号聚合。 */
    Account create(Account account);

    /** 修改账号启用状态。 */
    void updateStatus(Long id, UserStatusEnum status);

    /** 只更新账号手机号（与买家/卖家档案手机号保持同步）。 */
    void updatePhone(Long accountId, Phone phone);

    /** 校验原密码并修改为新密码。 */
    void changePassword(Long id, String oldPassword, String newPassword, PasswordAbility passwordAbility);

    /** 分页查询账号列表。 */
    PageResult<Account> page(int page, int size, String keyword, Integer status);
}
