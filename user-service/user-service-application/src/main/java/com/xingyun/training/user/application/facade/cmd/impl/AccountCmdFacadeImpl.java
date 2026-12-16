package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.config.UserContextHolder;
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
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * <p> @description 账号写操作门面：通过 AbilityProvider 选择密码/Token 实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class AccountCmdFacadeImpl implements AccountCmdFacade {

    private final AccountDomainFacade accountDomainFacade;
    private final BuyerDomainFacade buyerDomainFacade;
    private final SellerDomainFacade sellerDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;
    private final TokenAbilityProvider tokenAbilityProvider;
    private final SmsAbility smsAbility;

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
     * 密码登录：查账号 -> 校验状态/密码 -> 按角色解析身份 id -> 签发 token。
     */
    @Override
    public LoginResponse login(LoginRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        Account account = accountDomainFacade.getByAccount(accountName);
        PasswordAbility passwordAbility = passwordAbilityProvider.getDefault();
        AccountDomainService.checkLogin(account, request.getPassword(), passwordAbility);

        AccountInfo info = account.getAccountInfo();
        UserTypeEnum role = resolveRole(info);
        Long identityId = resolveIdentityId(account, role);
        UserContext userContext = new UserContext(account.getId(), identityId,
                role, info.getName());
        TokenAbility tokenAbility = tokenAbilityProvider.getDefault();
        LoginResponse response = new LoginResponse();
        response.setToken(tokenAbility.issue(userContext));
        response.setAccountId(account.getId());
        response.setIdentityId(identityId);
        response.setRole(role.name());
        response.setName(info.getName());
        return response;
    }

    /**
     * 一个账号只有一个身份：BUYER 对应买家，SELLER 对应卖家。
     */
    private UserTypeEnum resolveRole(AccountInfo info) {
        if (info == null || info.getRole() == null) {
            throw new BizException(UserServiceErrorCode.ROLE_INVALID);
        }
        return info.getRole();
    }

    /**
     * 按账号角色定位身份 id：买家取 buyer.id，卖家取 seller.id。
     */
    private Long resolveIdentityId(Account account, UserTypeEnum role) {
        return switch (role) {
            case BUYER -> buyerDomainFacade.getByAccountId(account.getId()).getId();
            case SELLER -> sellerDomainFacade.getByAccountId(account.getId()).getId();
        };
    }

    /**
     * 创建账号：账号唯一、密码由 PasswordAbility 加密、默认启用。
     */
    @Override
    public AccountResponse create(CreateAccountRequest request) {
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
        info.setRole(UserTypeEnum.from(request.getRole()));
        return AccountConverter.INSTANCE.toResponse(accountDomainFacade.create(account));
    }

    /** 修改密码。 */
    /** AI修改 */
    @Override
    public void changePassword(Long accountId, ChangePasswordRequest request) {
        // TODO 第一周作业：参考 AccountDomainFacade.changePassword
        if (request == null) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        if (!Objects.equals(current.getAccountId(), accountId)) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        accountDomainFacade.changePassword(accountId, request.getOldPassword(), request.getNewPassword(),
                passwordAbilityProvider.getDefault());
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long accountId, Integer status) {
        // TODO 第一周作业：UserStatusEnum.from + AccountDomainFacade.updateStatus
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        if (!Objects.equals(current.getAccountId(), accountId)) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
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
