package com.xingyun.training.user.application.facade.domain;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;

/**
 * <p> @description 领域门面，编排领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface AccountDomainFacade {

    /** 按登录账号查询账号聚合（不存在返回 null）。 */
    Account getByAccount(String account);

    /** 判断手机号是否已被账号占用。 */
    boolean existsByPhone(String phone);

    /** 将卖家资料中的姓名、手机号同步至关联账号。 */
    void updateProfile(Long id, String name, Phone phone);

    /** 按账号 id 查询账号聚合（不存在抛 ACCOUNT_NOT_FOUND）。 */
    Account getById(Long id);

    /** 创建并持久化账号聚合。 */
    Account create(Account account);

    /** 修改账号启用状态。 */
    void updateStatus(Long id, UserStatusEnum status);

    /** 校验原密码并修改为新密码。 */
    void changePassword(Long id, String oldPassword, String newPassword, PasswordAbility passwordAbility);

    /** 分页查询账号列表。 */
    PageResult<Account> page(int page, int size, String keyword, Integer status);
}
