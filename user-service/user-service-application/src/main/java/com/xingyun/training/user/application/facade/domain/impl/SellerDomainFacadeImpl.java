package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * <p> @description 卖家领域门面：编排卖家聚合领域能力。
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

    /** 创建卖家。 */
    @Override
    public Seller create(Seller seller) {
        return sellerRepository.save(seller);
    }

    /** 按卖家 id 查询并回填账号信息。 */
    @Override
    public Seller getById(Long id) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 按账号 id 查询卖家并回填账号信息。 */
    @Override
    public Seller getByAccountId(Long accountId) {
        Seller seller = sellerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 修改卖家资料。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        sellerRepository.update(id, consumer);
    }

    /** 修改卖家启用状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        getById(id);
        sellerRepository.updateStatus(id, status);
    }

    /** 分页查询卖家，并批量回填账号信息（避免 N+1 查询）。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        PageResult<Seller> result = sellerRepository.page(page, size, keyword, status);
        enrichList(result.getList());
        return result;
    }

    /**
     * 复用 AccountInfo：卖家单条查询时把完整账号信息挂回聚合根。
     */
    private void enrich(Seller seller) {
        Long accountId = seller.getAccountInfo() == null ? null : seller.getAccountInfo().getAccountId();
        if (accountId == null) {
            return;
        }
        accountRepository.findById(accountId)
                .map(Account::getAccountInfo)
                .ifPresent(seller::setAccountInfo);
    }

    /**
     * 批量回填 AccountInfo：先收集账号 id 一次批量查询，再按 Map 回填各卖家聚合根。
     */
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
