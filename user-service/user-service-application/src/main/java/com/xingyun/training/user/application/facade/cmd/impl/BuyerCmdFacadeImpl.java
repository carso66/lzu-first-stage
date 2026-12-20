package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.facade.cmd.BuyerCmdFacade;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.domain.service.BuyerDomainService;
import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

/**
 * <p> @description 买家写操作门面：注册、修改、启停。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class BuyerCmdFacadeImpl implements BuyerCmdFacade {

    private final AccountDomainFacade accountDomainFacade;
    private final BuyerDomainFacade buyerDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;

    public BuyerCmdFacadeImpl(AccountDomainFacade accountDomainFacade,
                              BuyerDomainFacade buyerDomainFacade,
                              PasswordAbilityProvider passwordAbilityProvider) {
        this.accountDomainFacade = accountDomainFacade;
        this.buyerDomainFacade = buyerDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
    }

    /**
     * 注册买家：同一事务内创建 account（BUYER）+ buyer，Buyer 复用 AccountInfo。
     */
    @Override
    @Transactional
    public BuyerResponse register(RegisterBuyerRequest request) {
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
        info.setRole(UserTypeEnum.BUYER);
        Account savedAccount = accountDomainFacade.create(account);

        Buyer buyer = BuyerDomainService.create(savedAccount, request.getName(), request.getPhone());
        Buyer savedBuyer = buyerDomainFacade.create(buyer);
        return BuyerConverter.INSTANCE.toResponse(savedBuyer);
    }

    /** 修改资料：仅本人可修改；手机号全局唯一校验，并与关联账号同步。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BuyerResponse update(Long buyerId, UpdateBuyerRequest request) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Buyer buyer = buyerDomainFacade.getById(buyerId);
        if (!Objects.equals(current.getAccountId(), buyer.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        String phone = request.getPhone();
        if (phone != null && !phone.isBlank()) {
            Account existing = accountDomainFacade.getByPhone(phone);
            if (existing != null && !Objects.equals(existing.getAccountInfo().getAccountId(),
                    buyer.getAccountInfo().getAccountId())) {
                throw new BizException(UserServiceErrorCode.PHONE_EXISTS);
            }
        }
        buyerDomainFacade.update(buyerId, b -> BuyerDomainService.updateProfile(
                b, request.getName(), request.getPhone(), request.getCooperationStatus()));
        if (phone != null && !phone.isBlank()) {
            accountDomainFacade.updatePhone(buyer.getAccountInfo().getAccountId(), Phone.of(phone));
        }
        return BuyerConverter.INSTANCE.toResponse(buyerDomainFacade.getById(buyerId));
    }

    /** 修改状态：仅本人可操作。 */
    @Override
    public void updateStatus(Long buyerId, Integer status) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Buyer buyer = buyerDomainFacade.getById(buyerId);
        if (!Objects.equals(current.getAccountId(), buyer.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        buyerDomainFacade.updateStatus(buyerId, userStatus);
    }
}
