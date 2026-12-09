package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.common.domain.dto.PageResult;

import java.util.List;

import org.springframework.stereotype.Service;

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
        PageResult<Buyer> result = buyerDomainFacade.page(page, size, keyword, status);
        List<BuyerResponse> list = result.getList().stream()
            .map(BuyerConverter.INSTANCE::toResponse)
            .toList();

        return PageResult.of(
                list,
                result.getTotal(),
                result.getPage(),
                result.getSize()
            );
    }
}
