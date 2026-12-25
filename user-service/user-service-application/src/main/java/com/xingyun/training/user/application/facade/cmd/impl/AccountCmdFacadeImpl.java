package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.converter.AccountConverter;
import com.xingyun.training.user.application.facade.cmd.AccountCmdFacade;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.account.ChangePasswordRequest;
import com.xingyun.training.user.client.domain.request.account.CreateAccountRequest;
import com.xingyun.training.user.client.domain.request.account.LoginRequest;
import com.xingyun.training.user.client.domain.request.account.SmsCodeRequest;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
import com.xingyun.training.user.client.domain.response.account.SmsCodeResponse;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.password.PasswordAbility;
import com.xingyun.training.user.domain.ability.sms.SmsAbility;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.service.AccountDomainService;
import com.xingyun.training.user.domain.service.BuyerDomainService;
import com.xingyun.training.user.domain.service.SellerDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 账号写操作门面：通过 AbilityProvider 选择密码/Token 实现。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
public class AccountCmdFacadeImpl implements AccountCmdFacade {

    private final AccountDomainFacade accountDomainFacade;
    private final BuyerDomainFacade buyerDomainFacade;
    private final SellerDomainFacade sellerDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;
    private final TokenAbilityProvider tokenAbilityProvider;
    private final SmsAbility smsAbility;

    /** 注入账号与角色档案门面，以及账号操作所需的外部能力。 */
    public AccountCmdFacadeImpl(AccountDomainFacade accountDomainFacade,
                                BuyerDomainFacade buyerDomainFacade,
                                SellerDomainFacade sellerDomainFacade,
                                PasswordAbilityProvider passwordAbilityProvider,
                                TokenAbilityProvider tokenAbilityProvider,
                                SmsAbility smsAbility) {
        this.accountDomainFacade = accountDomainFacade;
        this.buyerDomainFacade = buyerDomainFacade;
        this.sellerDomainFacade = sellerDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
        this.tokenAbilityProvider = tokenAbilityProvider;
        this.smsAbility = smsAbility;
    }

    /**
     * 校验账号状态和密码，查询对应角色档案后签发登录凭证。
     */
    @Override
    public LoginResponse login(LoginRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        Account account = accountDomainFacade.getByAccount(accountName);
        PasswordAbility passwordAbility = passwordAbilityProvider.getDefault();
        AccountDomainService.checkLogin(account, request.getPassword(), passwordAbility);

        AccountInfo info = account.getAccountInfo();
        Long accountId = account.getId();
        UserTypeEnum role = info.getRole();
        Long userId = switch (role) {
            case BUYER -> buyerDomainFacade.getByAccountId(accountId).getId();
            case SELLER -> sellerDomainFacade.getByAccountId(accountId).getId();
        };
        UserContext userContext = new UserContext(accountId, userId, role.name(), info.getName());
        TokenAbility tokenAbility = tokenAbilityProvider.getDefault();
        LoginResponse response = new LoginResponse();
        response.setToken(tokenAbility.issue(userContext));
        response.setAccountId(accountId);
        response.setUserId(userId);
        response.setRole(role.name());
        response.setName(info.getName());
        return response;
    }

    /**
     * 在同一事务内创建默认启用的账号及对应的角色档案。
     */
    @Override
    @Transactional
    public AccountResponse create(CreateAccountRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        UserTypeEnum role = UserTypeEnum.from(request.getRole());
        String shopName = request.getShopName();
        if (role == UserTypeEnum.SELLER && (shopName == null || shopName.isBlank())) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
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
        info.setRole(role);
        Account savedAccount = accountDomainFacade.create(account);
        switch (role) {
            case BUYER -> buyerDomainFacade.create(
                    BuyerDomainService.create(savedAccount, request.getName(), request.getPhone()));
            case SELLER -> sellerDomainFacade.create(
                    SellerDomainService.create(savedAccount, request.getName(), request.getPhone(), shopName));
        }
        return AccountConverter.INSTANCE.toResponse(savedAccount);
    }

    /** 修改密码。 */
    @Override
    @Transactional
    public void changePassword(Long accountId, ChangePasswordRequest request) {
        accountDomainFacade.changePassword(accountId, request.getOldPassword(), request.getNewPassword(),
                passwordAbilityProvider.getDefault());
    }

    /** 修改状态。 */
    @Override
    @Transactional
    public void updateStatus(Long accountId, Integer status) {
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        accountDomainFacade.updateStatus(accountId, userStatus);
    }

    /**
     * 调用短信能力发送验证码，返回 mock/真实服务生成的验证码。
     */
    @Override
    public SmsCodeResponse sendSmsCode(SmsCodeRequest request) {
        SmsCodeResponse response = new SmsCodeResponse();
        response.setCode(smsAbility.sendCode(request.getPhone()));
        return response;
    }
}
