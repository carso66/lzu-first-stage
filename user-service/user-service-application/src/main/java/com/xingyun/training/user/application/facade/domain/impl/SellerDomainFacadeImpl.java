package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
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
 * <p> @description 编排卖家仓储操作与关联账号信息回填。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
@Service
public class SellerDomainFacadeImpl implements SellerDomainFacade {

    private final SellerRepository sellerRepository;
    private final AccountRepository accountRepository;

    /** 初始化卖家领域门面。 */
    public SellerDomainFacadeImpl(SellerRepository sellerRepository, AccountRepository accountRepository) {
        this.sellerRepository = sellerRepository;
        this.accountRepository = accountRepository;
    }

    /** 保存新建卖家。 */
    @Override
    public Seller create(Seller seller) {
        return sellerRepository.save(seller);
    }

    /** 按卖家 ID 查询并回填账号信息。 */
    @Override
    public Seller getById(Long id) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 按账号 ID 查询卖家并回填账号信息。 */
    @Override
    public Seller getByAccountId(Long accountId) {
        Seller seller = sellerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        enrich(seller);
        return seller;
    }

    /** 按字段差异修改卖家资料。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        sellerRepository.update(id, consumer);
    }

    /** 使用本次读取的版本修改卖家启用状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        Seller seller = getById(id);
        if (sellerRepository.updateStatus(id, status, seller.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /** 查询卖家分页并批量回填本页的关联账号信息。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        PageResult<Seller> result = sellerRepository.page(page, size, keyword, status);
        List<Long> accountIds = result.getList().stream()
                .map(this::accountIdOf)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return result;
        }

        Map<Long, AccountInfo> accountInfoById = accountRepository.findByIds(accountIds).stream()
                .filter(account -> account.getAccountInfo() != null)
                .collect(Collectors.toMap(Account::getId, Account::getAccountInfo));
        for (Seller seller : result.getList()) {
            AccountInfo info = accountInfoById.get(accountIdOf(seller));
            if (info != null) {
                seller.setAccountInfo(info);
            }
        }
        return result;
    }

    private void enrich(Seller seller) {
        Long accountId = accountIdOf(seller);
        if (accountId != null) {
            accountRepository.findById(accountId).map(Account::getAccountInfo).ifPresent(seller::setAccountInfo);
        }
    }

    private Long accountIdOf(Seller seller) {
        AccountInfo info = seller.getAccountInfo();
        return info == null ? null : info.getAccountId();
    }
}
