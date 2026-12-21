package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.entity.SellerInfo;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;

import java.util.Objects;

/**
 * <p> @description 卖家领域服务：创建、启停校验、资料修改（第一周作业可继续补）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class SellerDomainService {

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

    /**
     * 禁用卖家不允许经营相关操作。
     */
    public static void assertEnabled(Seller seller) {
        if (seller.getSellerInfo().getStatus() == UserStatusEnum.DISABLED) {
            throw new BizException(UserServiceErrorCode.SELLER_DISABLED);
        }
    }

    /**
     * 校验当前账号对应的有效卖家，供发布、上架和下架的身份查询用例复用。
     *
     * <p>调用方负责从已验证的登录上下文取账号编号，并查询最新账号及卖家档案；
     * 本方法只判断领域规则，不访问数据库、Token 或线程上下文，也不修改传入对象。
     * 账号与档案必须均明确启用，角色必须为 SELLER，且关联账号一致。
     * 缺失、未知状态或关联错误统一拒绝，不改变已有详情查询和 assertEnabled 的语义。
     *
     * @param account 最新查询的账号聚合，不可用时允许传 null，由规则统一拒绝
     * @param seller 按该账号查询的卖家聚合，不可用时允许传 null，由规则统一拒绝
     * @throws BizException 不满足有效卖家条件时抛出 FORBIDDEN
     */
    public static void assertEffective(Account account, Seller seller) {
        // 先检查结构完整性，避免缺失档案或损坏数据变成空指针异常。
        if (account == null || account.getAccountInfo() == null
                || seller == null || seller.getAccountInfo() == null
                || seller.getSellerInfo() == null) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }

        AccountInfo accountInfo = account.getAccountInfo();
        SellerInfo sellerInfo = seller.getSellerInfo();

        // 使用真实账号的当前角色和状态；null 不是启用，不能沿用旧 Token 的快照放行。
        if (accountInfo.getRole() != UserTypeEnum.SELLER
                || accountInfo.getStatus() != UserStatusEnum.ENABLED
                || sellerInfo.getStatus() != UserStatusEnum.ENABLED) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }

        // 各自内部编号必须完整且一致；跨聚合只比较关联 accountId，不比较账号与卖家主键。
        if (account.getId() == null || seller.getId() == null
                || !Objects.equals(account.getId(), accountInfo.getAccountId())
                || !Objects.equals(seller.getId(), sellerInfo.getSellerId())
                || !Objects.equals(account.getId(), seller.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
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
