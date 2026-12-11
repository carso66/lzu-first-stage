package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.springframework.stereotype.Service;

import java.util.List;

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
