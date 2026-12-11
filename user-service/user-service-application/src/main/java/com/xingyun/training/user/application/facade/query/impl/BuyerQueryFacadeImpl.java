package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.AccountConverter;
import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.constants.PageConstants;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class BuyerQueryFacadeImpl implements BuyerQueryFacade {

    private final BuyerDomainFacade buyerDomainFacade;

    public BuyerQueryFacadeImpl(BuyerDomainFacade buyerDomainFacade) {
        this.buyerDomainFacade = buyerDomainFacade;
    }

    /** 按买家 id 查询详情。 */
    @Override
    public BuyerResponse detail(Long buyerId) {
        return BuyerConverter.INSTANCE.toResponse(buyerDomainFacade.getById(buyerId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<BuyerResponse> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 AccountQueryFacadeImpl.page（实现后）
        int normalizedPage = page < PageConstants.DEFAULT_PAGE ? PageConstants.DEFAULT_PAGE : page;
        int normalizedSize = size < PageConstants.MIN_SIZE
                ? PageConstants.DEFAULT_SIZE
                : Math.min(size, PageConstants.MAX_SIZE);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        UserStatusEnum.from(status);

        PageResult<Buyer> result = buyerDomainFacade.page(
                normalizedPage, normalizedSize, normalizedKeyword, status);
        List<BuyerResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream().map(BuyerConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), normalizedPage, normalizedSize);
    }
}

