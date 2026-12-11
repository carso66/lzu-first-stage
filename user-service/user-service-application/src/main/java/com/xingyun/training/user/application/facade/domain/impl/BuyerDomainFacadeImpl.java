package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.account.entity.AccountInfo;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.domain.aggregate.buyer.repository.BuyerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * <p> @description 买家领域门面：编排买家聚合领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class BuyerDomainFacadeImpl implements BuyerDomainFacade {

    private final BuyerRepository buyerRepository;
    private final AccountRepository accountRepository;

    public BuyerDomainFacadeImpl(BuyerRepository buyerRepository, AccountRepository accountRepository) {
        this.buyerRepository = buyerRepository;
        this.accountRepository = accountRepository;
    }

    /** 创建买家。 */
    @Override
    public Buyer create(Buyer buyer) {
        return buyerRepository.save(buyer);
    }

    /** 按买家 id 查询并回填账号信息。 */
    @Override
    public Buyer getById(Long id) {
        Buyer buyer = buyerRepository.findById(id)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        enrich(buyer);
        return buyer;
    }

    /** 按账号 id 查询买家并回填账号信息。 */
    @Override
    public Buyer getByAccountId(Long accountId) {
        Buyer buyer = buyerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        enrich(buyer);
        return buyer;
    }

    /** 修改买家资料。 */
    @Override
    public void update(Long id, Consumer<Buyer> consumer) {
        buyerRepository.update(id, consumer);
    }

    /** 修改买家启用状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        Buyer buyer = getById(id);
        if (buyerRepository.updateStatus(id, status, buyer.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /** 分页查询买家，并批量回填账号信息（避免 N+1 查询）。 */
    @Override
    public PageResult<Buyer> page(int page, int size, String keyword, Integer status) {
        PageResult<Buyer> result = buyerRepository.page(page, size, keyword, status);
        enrichList(result.getList());
        return result;
    }

    /**
     * 复用 AccountInfo：买家单条查询时把完整账号信息挂回聚合根。
     */
    private void enrich(Buyer buyer) {
        Long accountId = buyer.getAccountInfo() == null ? null : buyer.getAccountInfo().getAccountId();
        if (accountId == null) {
            return;
        }
        accountRepository.findById(accountId)
                .map(Account::getAccountInfo)
                .ifPresent(buyer::setAccountInfo);
    }

    /**
     * 批量回填 AccountInfo：先收集账号 id 一次批量查询，再按 Map 回填各买家聚合根。
     */
    private void enrichList(List<Buyer> buyers) {
        if (buyers == null || buyers.isEmpty()) {
            return;
        }
        List<Long> accountIds = buyers.stream()
                .map(Buyer::getAccountInfo)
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
        for (Buyer buyer : buyers) {
            Long accountId = buyer.getAccountInfo() == null ? null : buyer.getAccountInfo().getAccountId();
            if (accountId == null) {
                continue;
            }
            AccountInfo accountInfo = accountInfoMap.get(accountId);
            if (accountInfo != null) {
                buyer.setAccountInfo(accountInfo);
            }
        }
    }
}
