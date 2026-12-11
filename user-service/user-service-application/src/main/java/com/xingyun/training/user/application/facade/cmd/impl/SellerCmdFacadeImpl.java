package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.service.AccountDomainService;
import com.xingyun.training.user.domain.service.SellerDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 编排卖家注册、资料修改和启停。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
@Service
public class SellerCmdFacadeImpl implements SellerCmdFacade {

    private final AccountDomainFacade accountDomainFacade;
    private final SellerDomainFacade sellerDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;

    /** 初始化卖家命令门面。 */
    public SellerCmdFacadeImpl(AccountDomainFacade accountDomainFacade, SellerDomainFacade sellerDomainFacade,
                               PasswordAbilityProvider passwordAbilityProvider) {
        this.accountDomainFacade = accountDomainFacade;
        this.sellerDomainFacade = sellerDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
    }

    /** 在同一事务中创建卖家账号和档案。 */
    @Override
    @Transactional
    public SellerResponse register(RegisterSellerRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        if (accountDomainFacade.getByAccount(accountName) != null) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_EXISTS);
        }

        Account account = new Account();
        AccountInfo info = account.getAccountInfo();
        info.setAccount(accountName);
        info.setPassword(Password.of(passwordAbilityProvider.getDefault().encode(request.getPassword())));
        info.setName(request.getName());
        info.setPhone(Phone.of(request.getPhone()));
        info.setStatus(UserStatusEnum.ENABLED);
        info.setRole(UserTypeEnum.SELLER);
        Account savedAccount = accountDomainFacade.create(account);

        Seller seller = SellerDomainService.create(savedAccount, request.getName(), request.getPhone(),
                request.getShopName());
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.create(seller));
    }

    /** 局部修改卖家资料并返回更新后的档案。 */
    @Override
    @Transactional
    public SellerResponse update(Long sellerId, UpdateSellerRequest request) {
        sellerDomainFacade.update(sellerId, seller -> SellerDomainService.updateProfile(
                seller, request.getName(), request.getPhone(), request.getShopName()));
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 校验状态码后修改卖家启用状态。 */
    @Override
    @Transactional
    public void updateStatus(Long sellerId, Integer status) {
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        sellerDomainFacade.updateStatus(sellerId, userStatus);
    }
}
