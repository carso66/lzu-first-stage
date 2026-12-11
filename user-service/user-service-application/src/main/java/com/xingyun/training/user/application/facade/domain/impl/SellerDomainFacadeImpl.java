package com.xingyun.training.user.application.facade.domain.impl;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;

/**
 * <p> @description 领域门面，编排领域能力。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class SellerDomainFacadeImpl implements SellerDomainFacade {
    private final SellerRepository sellerRepository;

    public SellerDomainFacadeImpl(SellerRepository sellerRepository) {
        this.sellerRepository = sellerRepository;
    }

    /** 创建。 */
    @Override
    public Seller create(Seller seller) {
        return sellerRepository.save(seller);
    }

    /** 按 id 查询。 */
    @Override
    public Seller getById(Long id) {
        // TODO 第一周作业：调用 SellerRepository.findById，找不到抛 SELLER_NOT_FOUND
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /** 按账号 id 查询。 */
    @Override
    public Seller getByAccountId(Long accountId) {
        // TODO 第一周作业：调用 SellerRepository.findByAccountId
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /** 修改资料。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        // TODO 第一周作业：调用 SellerRepository.update
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /** 修改状态。 */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        // TODO 第一周作业：调用 SellerRepository.updateStatus
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /** 分页查询。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：调用 SellerRepository.page
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }
}
