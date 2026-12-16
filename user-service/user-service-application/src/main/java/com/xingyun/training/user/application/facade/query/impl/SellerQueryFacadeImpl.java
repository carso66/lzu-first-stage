package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 查询卖家详情及分页，转换为对外响应。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
@Service
public class SellerQueryFacadeImpl implements SellerQueryFacade {

    private final SellerDomainFacade sellerDomainFacade;

    /** 初始化卖家查询门面。 */
    public SellerQueryFacadeImpl(SellerDomainFacade sellerDomainFacade) {
        this.sellerDomainFacade = sellerDomainFacade;
    }

    /** 查询卖家详情。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 按关联账号 ID 查询卖家详情。 */
    @Override
    public SellerResponse detailByAccountId(Long accountId) {
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getByAccountId(accountId));
    }

    /** 分页查询卖家并脱敏响应手机号。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
        if (page <= 0 || size <= 0) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        UserStatusEnum.from(status);
        PageResult<Seller> result = sellerDomainFacade.page(page, size, keyword, status);
        List<SellerResponse> list = result.getList().stream()
                .map(SellerConverter.INSTANCE::toResponse)
                .toList();
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());
    }
}
