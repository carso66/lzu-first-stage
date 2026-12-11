package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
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
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.service.AccountDomainService;
import com.xingyun.training.user.domain.service.SellerDomainService;
import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * <p> @description 卖家写操作门面：注册、修改、启停。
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

    /**
     * 注册卖家：同一事务内创建 account（SELLER）+ seller，Seller 复用 AccountInfo。
     */
    @Override
    @Transactional
    public SellerResponse register(RegisterSellerRequest request) {
        String accountName = AccountDomainService.normalizeAccount(request.getAccount());
        String phone = SellerDomainService.normalizePhone(request.getPhone());
        if (accountDomainFacade.getByAccount(accountName) != null) {
            throw new BizException(UserServiceErrorCode.ACCOUNT_EXISTS);
        }
        checkPhoneAvailable(phone);

        Account account = new Account();
        AccountInfo info = account.getAccountInfo();
        info.setAccount(accountName);
        info.setPassword(Password.of(passwordAbilityProvider.getDefault().encode(request.getPassword())));
        info.setName(request.getName());
        info.setPhone(Phone.of(phone));
        info.setStatus(UserStatusEnum.ENABLED);
        info.setRole(UserTypeEnum.SELLER);
        Account savedAccount = accountDomainFacade.create(account);

        Seller seller = SellerDomainService.create(savedAccount, request.getName(), phone, request.getShopName());
        Seller savedSeller = sellerDomainFacade.create(seller);
        return SellerConverter.INSTANCE.toResponse(savedSeller);
    }

    /** 修改本人卖家资料，涉及姓名或手机号时同时同步关联账号。 */
    @Override
    @Transactional
    public SellerResponse update(Long sellerId, UpdateSellerRequest request) {
        Seller seller = getOwnedSeller(sellerId);
        String name = request.getName();
        String phone = request.getPhone() == null ? null : SellerDomainService.normalizePhone(request.getPhone());
        String shopName = request.getShopName();
        if ((name != null && name.isBlank()) || (shopName != null && shopName.isBlank())) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }

        Phone accountPhone = phone == null ? null : Phone.of(phone);
        if (accountPhone != null && !accountPhone.equals(seller.getAccountInfo().getPhone())) {
            checkPhoneAvailable(phone);
        }
        if (name != null || accountPhone != null) {
            accountDomainFacade.updateProfile(seller.getAccountInfo().getAccountId(), name, accountPhone);
        }
        sellerDomainFacade.update(sellerId, current -> SellerDomainService.updateProfile(current, name, phone, shopName));
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 启停本人卖家档案。 */
    @Override
    public void updateStatus(Long sellerId, Integer status) {
        getOwnedSeller(sellerId);
        UserStatusEnum userStatus = UserStatusEnum.from(status);
        if (userStatus == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        sellerDomainFacade.updateStatus(sellerId, userStatus);
    }

    private Seller getOwnedSeller(Long sellerId) {
        UserContext currentUser = UserContextHolder.get();
        if (currentUser == null || currentUser.getAccountId() == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Seller seller = sellerDomainFacade.getById(sellerId);
        if (!Objects.equals(currentUser.getAccountId(), seller.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        return seller;
    }

    private void checkPhoneAvailable(String phone) {
        if (accountDomainFacade.existsByPhone(phone)) {
            throw new BizException(UserServiceErrorCode.PHONE_EXISTS);
        }
    }
}
