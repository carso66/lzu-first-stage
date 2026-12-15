package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.service.SellerDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class SellerCmdFacadeImpl implements SellerCmdFacade {
    private final AccountDomainFacade accountDomainFacade;
    private final SellerDomainFacade sellerDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;

    public SellerCmdFacadeImpl(
            AccountDomainFacade accountDomainFacade,
            SellerDomainFacade sellerDomainFacade,
            PasswordAbilityProvider passwordAbilityProvider) {

        this.accountDomainFacade = accountDomainFacade;
        this.sellerDomainFacade = sellerDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
    }
    /** 注册。 */
    @Override
    @Transactional
    public SellerResponse register(RegisterSellerRequest request) {
        if (accountDomainFacade.getByAccount(request.getAccount()) != null) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_EXISTS);
        }

        Account account = new Account();
        AccountInfo info = account.getAccountInfo();
        info.setAccount(request.getAccount().trim());
        info.setPassword(Password.of(passwordAbilityProvider.getDefault().encode(request.getPassword())));
        info.setName(request.getName());
        info.setPhone(Phone.of(request.getPhone()));
        info.setStatus(UserStatusEnum.ENABLED);
        info.setRole(UserTypeEnum.SELLER);
        Account savedAccount = accountDomainFacade.create(account);

        Seller seller = SellerDomainService.create(savedAccount, request.getName(), request.getPhone(), request.getShopName());
        Seller savedSeller = sellerDomainFacade.create(seller);
        return SellerConverter.INSTANCE.toResponse(savedSeller);
    }

    /** 同一事务修改卖家资料，并同步关联账号的姓名、手机号。 */
    @Override
    @Transactional
    public SellerResponse update(Long sellerId, UpdateSellerRequest request) {
        Seller before = sellerDomainFacade.getById(sellerId);
        Long accountId = before.getAccountInfo().getAccountId();
        // 把修改资料的动作交给领域门面
        sellerDomainFacade.update(sellerId, seller ->
                SellerDomainService.updateProfile(
                        seller,
                        request.getName(),
                        request.getPhone(),
                        request.getShopName()
                )
        );

        accountDomainFacade.updateProfile(accountId, request.getName(), request.getPhone());

        // 更新后重新查询，转换为响应对象返回
        Seller seller = sellerDomainFacade.getById(sellerId);

        return SellerConverter.INSTANCE.toResponse(seller);
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long sellerId, Integer status) {
        UserStatusEnum userStatus = UserStatusEnum.from(status);

        // 拒绝空状态
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }

        // 调用领域门面更新状态
        sellerDomainFacade.updateStatus(sellerId, userStatus);
    }
}
