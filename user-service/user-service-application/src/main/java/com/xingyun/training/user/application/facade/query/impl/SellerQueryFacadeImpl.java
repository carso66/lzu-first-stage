package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.application.facade.query.PageQuery;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import org.springframework.stereotype.Service;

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

    /** 按卖家 id 查询详情。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById(sellerId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
        PageQuery.validate(page, size, status);
        var result = sellerDomainFacade.page(page, size, keyword, status);
        var responses = result.getList().stream().map(SellerConverter.INSTANCE::toResponse).toList();
        return PageResult.of(responses, result.getTotal(), result.getPage(), result.getSize());
    }
}
