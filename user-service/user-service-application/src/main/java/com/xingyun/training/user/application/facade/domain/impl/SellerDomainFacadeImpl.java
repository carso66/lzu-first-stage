package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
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

    public SellerDomainFacadeImpl(SellerRepository sellerRepository, AccountRepository accountRepository) {
        this.sellerRepository = sellerRepository;
        this.accountRepository = accountRepository;
    }
    /** 创建。 */
    @Override
    public Seller create(Seller seller) {
        // TODO 第一周作业：调用 SellerRepository.save
        return sellerRepository.save(seller);
    }

    /** 按 id 查询。 */
    @Override
    public Seller getById(Long id) {
        // TODO 第一周作业：调用 SellerRepository.findById，找不到抛 SELLER_NOT_FOUND
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 按账号 id 查询。 */
    @Override
    public Seller getByAccountId(Long accountId) {
        // TODO 第一周作业：调用 SellerRepository.findByAccountId
        Seller seller = sellerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 修改资料。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        // TODO 第一周作业：调用 SellerRepository.update
        sellerRepository.update(id, consumer);
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        // TODO 第一周作业：调用 SellerRepository.updateStatus
        getById(id);
        sellerRepository.updateStatus(id, status);
    }

    /** 分页查询。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：调用 SellerRepository.page
        PageResult<Seller> result = sellerRepository.page(page, size, keyword, status);
        enrichList(result.getList());
        return result;
    }

    private void enrich(Seller seller) {
        Long accountId = seller.getAccountInfo() == null ? null : seller.getAccountInfo().getAccountId();
        if (accountId == null) {
            return;
        }
        accountRepository.findById(accountId)
                .map(Account::getAccountInfo)
                .ifPresent(seller::setAccountInfo);
    }

    private void enrichList(List<Seller> sellers) {
        if (sellers == null || sellers.isEmpty()) {
            return;
        }
        List<Long> accountIds = sellers.stream()
                .map(Seller::getAccountInfo)
                .filter(Objects::nonNull)
                .map(AccountInfo::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        Map<Long, AccountInfo> accountInfoMap = accountRepository.findByIds(accountIds).stream()
                .filter(account -> account != null && account.getAccountInfo() != null)
                .filter(account -> account.getId() != null || account.getAccountInfo().getAccountId() != null)
                .collect(Collectors.toMap(
                        account -> account.getId() != null ? account.getId() : account.getAccountInfo().getAccountId(),
                        Account::getAccountInfo,
                        (left, right) -> left
                ));
        for (Seller seller : sellers) {
            Long accountId = seller.getAccountInfo() == null ? null : seller.getAccountInfo().getAccountId();
            if (accountId == null) {
                continue;
            }
            AccountInfo accountInfo = accountInfoMap.get(accountId);
            if (accountInfo != null) {
                seller.setAccountInfo(accountInfo);
            }
        }
    }

}
