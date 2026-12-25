package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.config.UserContextHolder;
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
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.service.SellerDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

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


    /** 注册。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SellerResponse register(RegisterSellerRequest request) {
        // TODO 第一周作业：参考 BuyerCmdFacadeImpl.register，创建账号（role=SELLER）+ 卖家
        if (accountDomainFacade.getByAccount(request.getAccount()) != null) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_EXISTS);
        }
        if (accountDomainFacade.getByPhone(request.getPhone()) != null) {
            throw new BizException(UserServiceErrorCode.PHONE_EXISTS);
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

    /** 修改资料：仅本人可修改；手机号全局唯一校验，并与关联账号同步。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SellerResponse update(Long sellerId, UpdateSellerRequest request) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Seller seller = sellerDomainFacade.getById(sellerId);
        if (!Objects.equals(current.getAccountId(), seller.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        String phone = request.getPhone();
        if (phone != null && !phone.isBlank()) {
            Account existing = accountDomainFacade.getByPhone(phone);
            if (existing != null && !Objects.equals(existing.getAccountInfo().getAccountId(),
                    seller.getAccountInfo().getAccountId())) {
                throw new BizException(UserServiceErrorCode.PHONE_EXISTS);
            }
        }
        sellerDomainFacade.update(sellerId, s -> SellerDomainService.updateProfile
                (s, request.getName(), request.getPhone(), request.getShopName()));
        if (phone != null && !phone.isBlank()) {
            accountDomainFacade.updatePhone(seller.getAccountInfo().getAccountId(), Phone.of(phone));
        }
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 修改状态：仅本人可操作。 */
    @Override
    public void updateStatus(Long sellerId, Integer status) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Seller seller = sellerDomainFacade.getById(sellerId);
        if (!Objects.equals(current.getAccountId(), seller.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        sellerDomainFacade.updateStatus(sellerId, userStatus);
    }
}
