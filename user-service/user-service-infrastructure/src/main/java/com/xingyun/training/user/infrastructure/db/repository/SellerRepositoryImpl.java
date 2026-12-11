package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.infrastructure.db.converter.BuyerPOConverter;
import com.xingyun.training.user.infrastructure.db.converter.SellerPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.BuyerPO;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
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
        SellerPO po = sellerMapper.selectById(id);

        if (po == null) {
            return Optional.empty();
        }

        Seller seller = SellerPOConverter.INSTANCE.toDomain(po);

        return Optional.of(seller);
    }

    /**
     * 按关联账号 id 查询卖家聚合。
     */
    @Override
    public Optional<Seller> findByAccountId(Long accountId) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.findByAccountId
        SellerPO po = sellerMapper.selectOne(new LambdaQueryWrapper<SellerPO>()
                .eq(SellerPO::getAccountId, accountId));
        return Optional.ofNullable(po).map(SellerPOConverter.INSTANCE::toDomain);
    }

    /**
     * 按关键字和状态分页查询卖家聚合。
     */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.page
        LambdaQueryWrapper<SellerPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SellerPO::getName, keyword).or().like(SellerPO::getPhone, keyword));
        }
        if (status != null) {
            wrapper.eq(SellerPO::getStatus, status);
        }
        wrapper.orderByDesc(SellerPO::getId);
        Page<SellerPO> result = sellerMapper.selectPage(new Page<>(page, size), wrapper);
        List<Seller> list = result.getRecords().stream().map(SellerPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }


    /**
     * 新增保存卖家聚合（仅用于新建持久化）。
     */
    @Override
    public Seller save(Seller seller) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.save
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
    }

    /**
     * 按字段差异局部更新卖家聚合。
     */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.update
        Seller before = findById(id).orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        Seller after = SellerPOConverter.INSTANCE.toDomain(SellerPOConverter.INSTANCE.toPO(before));
        consumer.accept(after);
        // 只 set 发生变化的字段，避免把未修改字段一起覆盖
        SellerPO po = new SellerPO();
        po.setId(id);
        boolean changed = false;
        if (!Objects.equals(before.getSellerInfo().getName(), after.getSellerInfo().getName())) {
            po.setName(after.getSellerInfo().getName());
            changed = true;
        }
        if (!Objects.equals(before.getSellerInfo().getPhone(), after.getSellerInfo().getPhone())) {
            po.setPhone(after.getSellerInfo().getPhone());
            changed = true;
        }
        if (!Objects.equals(before.getSellerInfo().getShopName(),
                after.getSellerInfo().getShopName())) {
            po.setShopName(after.getSellerInfo().getShopName());
            changed = true;
        }
        if (!Objects.equals(before.getSellerInfo().getStatus(), after.getSellerInfo().getStatus())) {
            po.setStatus(after.getSellerInfo().getStatus() == null
                    ? null : after.getSellerInfo().getStatus().getCode());
            changed = true;
        }
        if (!changed) {
            return;
        }
        po.setUpdatedAt(System.currentTimeMillis());
        sellerMapper.updateById(po);
    }

    /**
     * 只更新卖家启用/禁用状态。
     */
    @Override
    public void updateStatus(Long id, UserStatusEnum status) {
        // TODO 第一周作业：参考 BuyerRepositoryImpl.updateStatus
        SellerPO po = new SellerPO();
        po.setId(id);
        po.setStatus(status.getCode());
        po.setUpdatedAt(System.currentTimeMillis());
        sellerMapper.updateById(po);
    }
}
