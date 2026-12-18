package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.service.AccountDomainService;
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

    public SellerCmdFacadeImpl(AccountDomainFacade accountDomainFacade,
                               SellerDomainFacade sellerDomainFacade,
                               PasswordAbilityProvider passwordAbilityProvider) {
        this.accountDomainFacade = accountDomainFacade;
        this.sellerDomainFacade = sellerDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
    }


    /** 注册。（在同一事务内创建卖家角色账号和卖家档案） */
    @Override
    @Transactional
    public SellerResponse register(RegisterSellerRequest request) {
        // TODO 第一周作业：参考 BuyerCmdFacadeImpl.register，创建账号（role=SELLER）+ 卖家
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        if (accountDomainFacade.getByAccount(accountName) != null) {  // 规范账号名，再查重
            throw new BizException(UserServiceErrorCode.ACCOUNT_EXISTS);
        }

        // 构造并保存登录账号
        Account account = new Account();
        AccountInfo info = account.getAccountInfo();
        info.setAccount(accountName);
        info.setPassword(Password.of(
                passwordAbilityProvider.getDefault().encode(request.getPassword())
        ));
        info.setName(request.getName());
        info.setPhone(Phone.of(request.getPhone()));
        info.setStatus(UserStatusEnum.ENABLED);
        info.setRole(UserTypeEnum.SELLER);

        Account savedAccount = accountDomainFacade.create(account);

        // 用已经保存再账号创建卖家档案
        Seller seller = SellerDomainService.create(
                savedAccount, request.getName(), request.getPhone(), request.getShopName()
        );
        Seller savedSeller = sellerDomainFacade.create(seller);

        return SellerConverter.INSTANCE.toResponse(savedSeller);
//        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /** 修改资料。 */
    @Override
    public SellerResponse update(Long sellerId, UpdateSellerRequest request) {
        sellerDomainFacade.update(sellerId, seller -> SellerDomainService.updateProfile(
                seller, request.getName(), request.getPhone(), request.getShopName()));
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long sellerId, Integer status) {
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        sellerDomainFacade.updateStatus(sellerId, userStatus);
    }
}
