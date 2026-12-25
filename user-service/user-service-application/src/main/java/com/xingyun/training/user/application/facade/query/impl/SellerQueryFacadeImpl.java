package com.xingyun.training.user.application.facade.query.impl;
import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.domain.constants.PageConstants;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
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

    public SellerQueryFacadeImpl(SellerDomainFacade sellerDomainFacade) {
        this.sellerDomainFacade = sellerDomainFacade;
    }

    /** 查询详情：仅本人可查看。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        UserContext current = UserContextHolder.get();
        if (current == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Seller seller = sellerDomainFacade.getById(sellerId);
        if (!Objects.equals(current.getAccountId(), seller.getAccountInfo().getAccountId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        return SellerConverter.INSTANCE.toResponse(seller);
    }

    /** 分页查询。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 BuyerQueryFacadeImpl.page
        int normalizedPage = page < PageConstants.DEFAULT_PAGE ? PageConstants.DEFAULT_PAGE : page;
        int normalizedSize = size < PageConstants.MIN_SIZE
                ? PageConstants.DEFAULT_SIZE
                : Math.min(size, PageConstants.MAX_SIZE);
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        UserStatusEnum.from(status);

        PageResult<Seller> result = sellerDomainFacade.page(
                normalizedPage, normalizedSize, normalizedKeyword, status);
        List<SellerResponse> list = result.getList() == null
                ? List.of()
                : result.getList().stream().map(SellerConverter.INSTANCE::toResponse).toList();
        return PageResult.of(list, result.getTotal(), normalizedPage, normalizedSize);
    }
}
