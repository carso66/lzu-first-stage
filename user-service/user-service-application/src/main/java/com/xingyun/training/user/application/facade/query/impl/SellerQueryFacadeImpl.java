package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.service.SellerDomainService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class SellerQueryFacadeImpl implements SellerQueryFacade {
    private final SellerDomainFacade sellerDomainFacade;
    /** 独立读取真实账号，不能把卖家内嵌信息或 Token 快照当成账号存在性证明。 */
    private final AccountDomainFacade accountDomainFacade;

    /** 由 Query 协调两个聚合的领域门面，不让 DomainFacade 之间互相调用。 */
    public SellerQueryFacadeImpl(SellerDomainFacade sellerDomainFacade,
                                 AccountDomainFacade accountDomainFacade) {
        this.sellerDomainFacade = sellerDomainFacade;
        this.accountDomainFacade = accountDomainFacade;
    }

    /**
     * 当前有效卖家：登录账号 -> 实时账号和档案 -> 领域校验 -> 精简身份响应。
     * 每次调用均重新取数，不缓存结果；不接受外部指定账号，也不读取 userId 作为卖家编号。
     */
    @Override
    public CurrentSellerResponse current() {
        UserContext current = UserContextHolder.get();
        if (current == null || current.getAccountId() == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Long accountId = current.getAccountId();

        Account account;
        Seller seller;
        try {
            account = accountDomainFacade.getById(accountId);
            seller = sellerDomainFacade.getByAccountId(accountId);
        } catch (BizException exception) {
            // 仅为本用例收敛明确的缺失身份；原详情仍返回 404，其他异常按原语义向上抛出。
            if (exception.getCode() == UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode()
                    || exception.getCode() == UserServiceErrorCode.SELLER_NOT_FOUND.getCode()) {
                throw new BizException(UserServiceErrorCode.FORBIDDEN);
            }
            throw exception;
        }

        // 除领域内部关联一致外，还必须与本次登录账号相符，不能把其他账号的完整对象当成成功结果。
        if (account != null && !Objects.equals(accountId, account.getId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        SellerDomainService.assertEffective(account, seller);
        return SellerConverter.INSTANCE.toCurrentResponse(seller);
    }

    /** 查询详情。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        // TODO 第一周作业：参考 BuyerQueryFacadeImpl.detail
        return SellerConverter.INSTANCE.toResponse(
                sellerDomainFacade.getById(sellerId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
       PageResult<Seller> result = sellerDomainFacade.page(page, size, keyword, status);
       List<SellerResponse> list = result.getList().stream()
               .map(SellerConverter.INSTANCE::toResponse)
               .toList();
       return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }
}
