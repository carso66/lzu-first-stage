package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.application.converter.SellerConverter;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import java.util.List;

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

    /** 查询详情。 */
    @Override
    public SellerResponse detail(Long sellerId) {
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getById((sellerId)));
    }

    /** 按关联账号 ID 查询详情，只允许本人查询。 */
    @Override
    public SellerResponse detailByAccountId(Long accountId) {
        UserContext current = UserContextHolder.get();
        if (current == null || current.getAccountId() == null || !current.getAccountId().equals(accountId)) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        return SellerConverter.INSTANCE.toResponse(sellerDomainFacade.getByAccountId(accountId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<SellerResponse> page(int page, int size, String keyword, Integer status) {
        PageResult<Seller> result = sellerDomainFacade.page(page, size, keyword, status);
        List<SellerResponse> list = result.getList().stream()
            .map(SellerConverter.INSTANCE::toResponse)
            .toList();

        return PageResult.of(
                list,
                result.getTotal(),
                result.getPage(),
                result.getSize()
            );
    }
}
