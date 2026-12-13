package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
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
public class SellerQueryFacadeImpl implements SellerQueryFacade {

    /** 卖家领域门面，负责查询及账号信息回填。 */
    private final SellerDomainFacade sellerDomainFacade;

    /** 通过构造器接收卖家领域门面。 */
    public SellerQueryFacadeImpl(SellerDomainFacade sellerDomainFacade) {
        this.sellerDomainFacade = sellerDomainFacade;
    }

    /** 查询详情。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        Seller seller = sellerDomainFacade.getById(sellerId);
        return SellerConverter.INSTANCE.toResponse(seller);
    }

    /** 分页查询。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
        // 查询卖家分页，领域门面已批量回填账号信息
        PageResult<Seller> result =
                sellerDomainFacade.page(page, size, keyword, status);

        // 将当前页的卖家转换为响应对象
        List<SellerResponse> responseList = new ArrayList<>();
        for (Seller seller : result.getList()) {
            SellerResponse response = SellerConverter.INSTANCE.toResponse(seller);
            responseList.add(response);
        }

        // 保留原分页信息，空页也正常返回空列表
        return PageResult.of(
                responseList,
                result.getTotal(),
                result.getPage(),
                result.getSize()
        );
    }
}
