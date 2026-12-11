package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;

/**
 * <p> @description 卖家领域服务：创建、启停校验与资料修改。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class SellerDomainService {

    private static final String PHONE_PATTERN = "[0-9]{11}";

    private SellerDomainService() {
    }

    /**
     * 创建卖家：SellerInfo 放卖家字段，AccountInfo 复用账号聚合的实体。
     */
    public static Seller create(Account account, String name, String phone, String shopName) {
        Seller seller = new Seller();
        seller.setAccountInfo(account.getAccountInfo());
        seller.getSellerInfo().setName(name);
        seller.getSellerInfo().setPhone(phone);
        seller.getSellerInfo().setShopName(shopName);
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        return seller;
    }

    /** 将注册和资料维护使用的手机号规范化为 11 位数字。 */
    public static String normalizePhone(String phone) {
        if (phone == null) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        String normalized = phone.strip();
        if (!normalized.matches(PHONE_PATTERN)) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        return normalized;
    }

    /**
     * 禁用卖家不允许经营相关操作。
     */
    public static void assertEnabled(Seller seller) {
        if (seller.getSellerInfo().getStatus() == UserStatusEnum.DISABLED) {
            throw new BizException(UserServiceErrorCode.SELLER_DISABLED);
        }
    }

    /**
     * 只更新传入的字段，null 表示不修改。
     */
    public static void updateProfile(Seller seller, String name, String phone, String shopName) {
        if (name != null && !name.isBlank()) {
            seller.getSellerInfo().setName(name);
        }
        if (phone != null && !phone.isBlank()) {
            seller.getSellerInfo().setPhone(phone);
        }
        if (shopName != null && !shopName.isBlank()) {
            seller.getSellerInfo().setShopName(shopName);
        }
    }
}
