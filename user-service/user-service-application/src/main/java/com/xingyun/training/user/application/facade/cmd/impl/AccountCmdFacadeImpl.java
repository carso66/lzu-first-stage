package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.application.converter.AccountConverter;
import com.xingyun.training.user.application.facade.cmd.AccountCmdFacade;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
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

/**
 * <p> @description 账号写操作门面：通过 AbilityProvider 选择密码/Token 实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class AccountCmdFacadeImpl implements AccountCmdFacade {

    private final AccountDomainFacade accountDomainFacade;
    private final PasswordAbilityProvider passwordAbilityProvider;
    private final TokenAbilityProvider tokenAbilityProvider;
    private final SmsAbility smsAbility;
    private final SellerDomainFacade sellerDomainFacade;
    private final BuyerDomainFacade buyerDomainFacade;

    public AccountCmdFacadeImpl(AccountDomainFacade accountDomainFacade,
                                PasswordAbilityProvider passwordAbilityProvider,
                                TokenAbilityProvider tokenAbilityProvider,
                                SmsAbility smsAbility,
                                SellerDomainFacade sellerDomainFacade,
                                BuyerDomainFacade buyerDomainFacade) {
        this.accountDomainFacade = accountDomainFacade;
        this.passwordAbilityProvider = passwordAbilityProvider;
        this.tokenAbilityProvider = tokenAbilityProvider;
        this.smsAbility = smsAbility;
        this.sellerDomainFacade = sellerDomainFacade;
        this.buyerDomainFacade = buyerDomainFacade;
    }

    /**
     * 密码登录：查账号 -> 校验状态/密码 -> 签发 token。
     */
    @Override
    public LoginResponse login(LoginRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        Account account = accountDomainFacade.getByAccount(accountName);
        PasswordAbility passwordAbility = passwordAbilityProvider.getDefault();
        AccountDomainService.checkLogin(account, request.getPassword(), passwordAbility);

        AccountInfo info = account.getAccountInfo();
        // 账号 ID 标识登录账号，userId 对应当前角色的业务档案 ID。
        Long accountId = account.getId();
        Long userId = null;
        if (info.getRole() == UserTypeEnum.SELLER) {
            userId = sellerDomainFacade.getByAccountId(accountId).getId();
        } else if (info.getRole() == UserTypeEnum.BUYER) {
            userId = findBuyerId(accountId);
        }
        UserContext userContext = new UserContext(accountId, userId,
                info.getRole().name(), info.getName());
        TokenAbility tokenAbility = tokenAbilityProvider.getDefault();
        LoginResponse response = new LoginResponse();
        response.setToken(tokenAbility.issue(userContext));
        response.setAccountId(accountId);
        response.setUserId(userId);
        response.setRole(info.getRole().name());
        response.setName(info.getName());
        return response;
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
    @Override
    public void changePassword(Long accountId, ChangePasswordRequest request) {
        // 获取项目已有的密码处理能力
        PasswordAbility passwordAbility = passwordAbilityProvider.getDefault();

        // 将参数交给已有的改密方法处理
        accountDomainFacade.changePassword(
                accountId,
                request.getOldPassword(),
                request.getNewPassword(),
                passwordAbility
        );
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long accountId, Integer status) {
        // 将数字状态转换成枚举
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        // 空状态不允许提交
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        // 调用已有能力，更新账号状态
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

    /** 兼容仅创建账号的历史数据，缺少档案时不签发买家档案 ID。 */
    private Long findBuyerId(Long accountId) {
        try {
            return buyerDomainFacade.getByAccountId(accountId).getId();
        } catch (BizException exception) {
            if (exception.getCode() == UserServiceErrorCode.BUYER_NOT_FOUND.getCode()) {
                return null;
            }
            throw exception;
        }
    }
}
