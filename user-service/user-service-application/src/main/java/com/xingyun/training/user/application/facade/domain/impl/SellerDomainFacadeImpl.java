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
        return sellerRepository.save(seller);
    }

    /** 按 id 查询。 */
    @Override
    public Seller getById(Long id) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 按账号 id 查询。 */
    @Override
    public Seller getByAccountId(Long accountId) {
        Seller seller = sellerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 修改资料。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        sellerRepository.update(id, consumer);
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        if (status == null) {
            throw new BizException(UserServiceErrorCode.STATUS_INVALID);
        }
        getById(id);
        sellerRepository.updateStatus(id, status);
    }

    /** 分页查询。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        PageResult<Seller> result = sellerRepository.page(page, size, keyword, status);
        enrichList(result.getList());
        return result;
    }

    private void enrich(Seller seller) {
        if (seller.getAccountInfo() == null
                || seller.getAccountInfo().getAccountId() == null) {
            return;
        }
        accountRepository.findById(seller.getAccountInfo().getAccountId())
                .map(Account::getAccountInfo)
                .ifPresent(seller::setAccountInfo);
    }

    /** 批量回填卖家列表的账号信息，避免逐个卖家查询账号。 */
    private void enrichList(List<Seller> sellers) {
        if (sellers == null || sellers.isEmpty()) {
            return;
        }

        List<Long> accountIds = sellers.stream()
                .filter(seller -> seller.getAccountInfo() != null)
                .map(seller -> seller.getAccountInfo().getAccountId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }

        Map<Long, AccountInfo> accountInfoById = accountRepository.findByIds(accountIds).stream()
                .filter(Objects::nonNull)
                .filter(account -> account.getId() != null && account.getAccountInfo() != null)
                .collect(Collectors.toMap(
                        Account::getId,
                        Account::getAccountInfo,
                        (first, ignored) -> first
                ));

        for (Seller seller : sellers) {
            AccountInfo currentInfo = seller.getAccountInfo();
            if (currentInfo == null || currentInfo.getAccountId() == null) {
                continue;
            }

            AccountInfo fullInfo = accountInfoById.get(currentInfo.getAccountId());
            if (fullInfo != null) {
                seller.setAccountInfo(fullInfo);
            }
        }
    }
}
