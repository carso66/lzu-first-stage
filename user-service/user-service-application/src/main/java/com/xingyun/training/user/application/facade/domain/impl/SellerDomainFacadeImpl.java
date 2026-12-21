package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p> @description 领域门面，编排领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class SellerDomainFacadeImpl implements SellerDomainFacade {
    private final SellerRepository sellerRepository;
    private final AccountRepository accountRepository;

    public SellerDomainFacadeImpl(SellerRepository sellerRepository,
                                  AccountRepository accountRepository) {
        this.sellerRepository = sellerRepository;
        this.accountRepository = accountRepository;
    }

    /**
     * 创建。
     */
    @Override
    public Seller create(Seller seller) {
        return sellerRepository.save(seller);
    }

    /**
     * 按卖家 id 查询并回填账号信息。
     */
    @Override
    public Seller getById(Long id) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() ->
                        new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /**
     * 按账号 id 查询卖家并回填账号信息。
     */
    @Override
    public Seller getByAccountId(Long accountId) {
        Seller seller = sellerRepository.findByAccountId(accountId)
                .orElseThrow(() ->
                        new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /**
     * 修改资料。
     */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        sellerRepository.update(id, consumer);
    }

    /**
     * 修改状态。（确认卖家存在后修改）
     */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        getById(id);
        sellerRepository.updateStatus(id, status);
    }

    /**
     * 分页查询。
     */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        PageResult<Seller> result = sellerRepository.page(page, size, keyword, status);
        enrichList(result.getList());
        return result;
    }

    /**
     * 根据关联账号编号，回填完整账号信息。
     */
    private void enrich(Seller seller) {
        Long accountId = seller.getAccountInfo() == null
                ? null
                : seller.getAccountInfo().getAccountId();
        if (accountId == null) {
            return;
        }

        accountRepository.findById(accountId)
                .map(Account::getAccountInfo)
                .ifPresent(seller::setAccountInfo);
    }

    /**
     * 一次批量查询当前关联账号，再按编号回填。
     */
    private void enrichList(List<Seller> sellers) {
        // 处理没有卖家的情况
        if (sellers == null || sellers.isEmpty()) {
            return;
        }

        // 从卖家列表中提取账号编号
        List<Long> accountIds = sellers.stream()
                .map(Seller::getAccountInfo)  // 从每个卖家中取出  1.等价语法 .map(seller -> seller.getAccountInfo())
                .filter(Objects::nonNull)  // 排除空的资料对象（防止空对象调用方法）   2.
                .map(AccountInfo::getAccountId)  // 从账号资料中取出 accountId
                .filter(Objects::nonNull)// 排除空的编号（防止空编号传给仓储层）
                .distinct() // 去掉重复编号
                .toList();  // 执行处理并把结果收成列表

        // 确认是否有值得查询的编号
        if (accountIds.isEmpty()) {
            return;
        }

        // 批量查询账号，并把结果整理成 Map
        Map<Long, AccountInfo> accountInfoMap = accountRepository.findByIds(accountIds).stream()    // 取回账号
                .filter(account -> account != null && account.getAccountInfo() != null)
                .filter(account -> account.getId() != null
                        || account.getAccountInfo().getAccountId() != null)  // 过滤不完整的数据
                .collect(Collectors.toMap(   // Collectors.toMap(keyMapper, valueMapper, mergeFunction) mergeFunction 冲突合并函数
                        account -> account.getId() != null
                                ? account.getId() : account.getAccountInfo().getAccountId(),
                        Account::getAccountInfo,
                        (left, right) -> left)); // 3.先到先得，保留先放入的

        // 把账号资料填回卖家
        for (Seller seller : sellers) {
            Long accountId = seller.getAccountInfo() == null
                    ? null : seller.getAccountInfo().getAccountId();
            AccountInfo accountInfo = accountInfoMap.get(accountId);
            if (accountInfo != null) {
                seller.setAccountInfo(accountInfo);
            }
        }

    }
}