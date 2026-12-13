package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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
        // 1. 调用已有能力，查询这一页买家
        PageResult<Buyer> result =
                buyerDomainFacade.page(page, size, keyword, status);
        // 2. 将买家列表转换成响应列表
        List<BuyerResponse> responseList = new ArrayList<>();
        for (Buyer buyer : result.getList()) {
            BuyerResponse response =
                    BuyerConverter.INSTANCE.toResponse(buyer);
            responseList.add(response);
        }
        // 3. 保留分页信息，返回转换后的结果
        return PageResult.of(
                responseList,
                result.getTotal(),
                result.getPage(),
                result.getSize()
        );
    }
}
