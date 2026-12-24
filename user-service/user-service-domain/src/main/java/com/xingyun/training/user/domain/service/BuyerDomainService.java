package com.xingyun.training.user.domain.service;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.enums.buyer.CooperationStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.entity.BuyerInfo;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;

import java.util.Objects;

/**
 * <p> @description 买家领域服务：创建、启停校验、资料修改（充血方法集中在这里）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class BuyerDomainService {

    private BuyerDomainService() {
    }

    /**
     * 创建买家：BuyerInfo 放买家字段，AccountInfo 直接复用账号聚合的实体。
     */
    public static Buyer create(Account account, String name, String phone) {
        Buyer buyer = new Buyer();
        buyer.setAccountInfo(account.getAccountInfo());
        buyer.getBuyerInfo().setName(name);
        buyer.getBuyerInfo().setPhone(phone);
        buyer.getBuyerInfo().setStatus(UserStatusEnum.ENABLED);
        buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.IN_PROGRESS.getCode());
        return buyer;
    }

    /**
     * 禁用买家不允许下单。
     */
    public static void assertEnabled(Buyer buyer) {
        if (buyer.getBuyerInfo().getStatus() == UserStatusEnum.DISABLED) {
            throw new BizException(UserServiceErrorCode.BUYER_DISABLED);
        }
    }

    /**
     * 校验当前账号对应的有效买家，供支付域查询下单买家身份时复用。
     *
     * <p>与卖家身份校验保持一致：只判断领域规则，不访问数据库、Token 或线程上下文；
     * 账号和买家档案必须明确填写为启用，真实账号角色必须为 BUYER，且账号与买家的关联一致。
     * 缺失档案、空状态或内部编号损坏时统一拒绝，不影响原有详情与分页查询的语义。
     *
     * @param account 最新查询的账号聚合，不可用时允许传 null，由本规则统一拒绝
     * @param buyer 按该账号查询的买家聚合，不可用时允许传 null，由本规则统一拒绝
     * @throws BizException 不满足有效买家条件时抛出 FORBIDDEN
     */
    public static void assertEffective(Account account, Buyer buyer) {
        // 先检查结构完整性，避免缺失档案或损坏数据变成空指针异常。
        if (account == null || account.getAccountInfo() == null
                || buyer == null || buyer.getAccountInfo() == null
                || buyer.getBuyerInfo() == null) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }

        AccountInfo accountInfo = account.getAccountInfo();
        BuyerInfo buyerInfo = buyer.getBuyerInfo();

        // 使用真实账号的当前角色和状态；null 不能视为启用，也不能信任旧 Token 里的角色快照。
        if (accountInfo.getRole() != UserTypeEnum.BUYER
                || accountInfo.getStatus() != UserStatusEnum.ENABLED
                || buyerInfo.getStatus() != UserStatusEnum.ENABLED) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }

        // 各自主键必须完整；跨聚合只比较关联 accountId，不把账号主键和买家主键混为一谈。
        if (account.getId() == null || buyer.getId() == null
                || !Objects.equals(account.getId(), accountInfo.getAccountId())
                || !Objects.equals(buyer.getId(), buyerInfo.getBuyerId())
                || !Objects.equals(account.getId(), buyer.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
    }

    /**
     * 只更新传入的字段，null 表示不修改。
     */
    public static void updateProfile(Buyer buyer, String name, String phone, Integer cooperationStatus) {
        if (name != null && !name.isBlank()) {
            buyer.getBuyerInfo().setName(name);
        }
        if (phone != null && !phone.isBlank()) {
            buyer.getBuyerInfo().setPhone(phone);
        }
        if (cooperationStatus != null) {
            buyer.getBuyerInfo().setCooperationStatus(CooperationStatusEnum.from(cooperationStatus).getCode());
        }
    }
}
