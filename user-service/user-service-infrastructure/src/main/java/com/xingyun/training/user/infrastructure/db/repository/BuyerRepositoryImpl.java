package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.domain.aggregate.BaseEntity;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.domain.aggregate.buyer.repository.BuyerRepository;
import com.xingyun.training.user.infrastructure.db.converter.BuyerPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.BuyerPO;
import com.xingyun.training.user.infrastructure.db.mapper.BuyerMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 买家仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class BuyerRepositoryImpl implements BuyerRepository {

    private final BuyerMapper buyerMapper;

    public BuyerRepositoryImpl(BuyerMapper buyerMapper) {
        this.buyerMapper = buyerMapper;
    }

    /**
     * 按买家 id 查询买家聚合。
     */
    @Override
    public Optional<Buyer> findById(Long id) {
        return Optional.ofNullable(buyerMapper.selectById(id)).map(BuyerPOConverter.INSTANCE::toDomain);
    }

    /**
     * 按关联账号 id 查询买家聚合。
     */
    @Override
    public Optional<Buyer> findByAccountId(Long accountId) {
        BuyerPO po = buyerMapper.selectOne(new LambdaQueryWrapper<BuyerPO>()
                .eq(BuyerPO::getAccountId, accountId));
        return Optional.ofNullable(po).map(BuyerPOConverter.INSTANCE::toDomain);
    }

    /**
     * 按关键字和状态分页查询买家聚合。
     */
    @Override
    public PageResult<Buyer> page(int page, int size, String keyword, Integer status) {
        LambdaQueryWrapper<BuyerPO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(BuyerPO::getName, keyword).or().like(BuyerPO::getPhone, keyword));
        }
        if (status != null) {
            wrapper.eq(BuyerPO::getStatus, status);
        }
        wrapper.orderByDesc(BuyerPO::getId);
        Page<BuyerPO> result = buyerMapper.selectPage(new Page<>(page, size), wrapper);
        List<Buyer> list = result.getRecords().stream().map(BuyerPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(list, result.getTotal(), page, size);
    }

    /**
     * 新增保存买家；仅用于新建持久化，更新请走 {@link #update(Long, Consumer)} /
     * {@link #updateStatus(Long, UserStatusEnum, Integer)}，禁止整对象覆盖。
     */
    @Override
    public Buyer save(Buyer buyer) {
        BuyerPO po = BuyerPOConverter.INSTANCE.toPO(buyer);
        if (po == null || po.getId() != null) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        buyerMapper.insert(po);
        buyer.setId(po.getId());
        buyer.getBuyerInfo().setBuyerId(po.getId());
        buyer.setCreatedAt(po.getCreatedAt());
        buyer.setUpdatedAt(po.getUpdatedAt());
        buyer.setVersion(po.getVersion());
        return buyer;
    }

    /**
     * 用 consumer 显式指定要更新的字段；先加载领域对象深拷贝，修改后按字段 diff 局部回写。
     */
    @Override
    public void update(Long id, Consumer<Buyer> consumer) {
        Buyer before = findById(id).orElseThrow(() -> new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        Buyer after = BuyerPOConverter.INSTANCE.toDomain(BuyerPOConverter.INSTANCE.toPO(before));
        consumer.accept(after);

        // 只 set 发生变化的字段，避免把未修改字段一起覆盖
        BuyerPO po = new BuyerPO();
        po.setId(id);
        boolean changed = false;
        if (!Objects.equals(before.getBuyerInfo().getName(), after.getBuyerInfo().getName())) {
            po.setName(after.getBuyerInfo().getName());
            changed = true;
        }
        if (!Objects.equals(before.getBuyerInfo().getPhone(), after.getBuyerInfo().getPhone())) {
            po.setPhone(after.getBuyerInfo().getPhone());
            changed = true;
        }
        if (!Objects.equals(before.getBuyerInfo().getCooperationStatus(),
                after.getBuyerInfo().getCooperationStatus())) {
            po.setCooperationStatus(after.getBuyerInfo().getCooperationStatus());
            changed = true;
        }
        if (!Objects.equals(before.getBuyerInfo().getStatus(), after.getBuyerInfo().getStatus())) {
            po.setStatus(after.getBuyerInfo().getStatus() == null
                    ? null : after.getBuyerInfo().getStatus().getCode());
            changed = true;
        }
        if (!changed) {
            return;
        }
        if (updateAtVersion(po, before.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /**
     * 按预期版本更新状态，返回影响行数。
     */
    @Override
    public int updateStatus(Long id, UserStatusEnum status, Integer expectedVersion) {
        BuyerPO po = new BuyerPO();
        po.setId(id);
        po.setStatus(status.getCode());
        return updateAtVersion(po, expectedVersion);
    }

    private int updateAtVersion(BuyerPO changes, Integer expectedVersion) {
        changes.setUpdatedAt(System.currentTimeMillis());
        LambdaUpdateWrapper<BuyerPO> condition = new LambdaUpdateWrapper<BuyerPO>()
                .eq(BuyerPO::getId, changes.getId())
                .eq(BuyerPO::getVersion, expectedVersion)
                .setSql("version = version + 1");
        return buyerMapper.update(changes, condition);
    }
}
