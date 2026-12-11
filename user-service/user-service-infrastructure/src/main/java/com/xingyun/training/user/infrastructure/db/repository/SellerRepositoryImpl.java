package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.infrastructure.db.converter.SellerPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.infrastructure.db.converter.SellerPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import org.springframework.stereotype.Repository;

import java.awt.desktop.UserSessionEvent;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 卖家仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class SellerRepositoryImpl implements SellerRepository {

    private final SellerMapper sellerMapper;

    public SellerRepositoryImpl(SellerMapper sellerMapper) {
        this.sellerMapper = sellerMapper;
    }

    /**
     * 按卖家 id 查询卖家聚合。
     */
    @Override
    public Optional<Seller> findById(Long id) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.findById
        return Optional.ofNullable(sellerMapper.selectById(id))
                .map(SellerPOConverter.INSTANCE::toDomain);
//        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /**
     * 按关联账号 id 查询卖家聚合。
     */
    @Override
    public Optional<Seller> findByAccountId(Long accountId) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.findByAccountId
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /**
     * 按关键字和状态分页查询卖家聚合。
     */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.page
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /**
     * 新增保存卖家聚合（仅用于新建持久化）。
     */
    @Override
    public Seller save(Seller seller) {
        SellerPO po = SellerPOConverter.INSTANCE.toPO(seller);
        if (po == null || po.getId() != null) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }

        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);

        sellerMapper.insert(po);

        seller.setId(po.getId());
        seller.getSellerInfo().setSellerId(po.getId());
        seller.setCreatedAt(po.getCreatedAt());
        seller.setUpdatedAt(po.getUpdatedAt());
        seller.setVersion(po.getVersion());
        return seller;
//        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /**
     * 按字段差异局部更新卖家聚合。
     */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.update
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }

    /**
     * 只更新卖家启用/禁用状态。
     */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.updateStatus
        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);
    }
}
