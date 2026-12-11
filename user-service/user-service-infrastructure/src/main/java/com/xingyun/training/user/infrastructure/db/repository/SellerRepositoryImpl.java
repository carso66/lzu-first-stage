package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.seller.entity.SellerInfo;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.converter.SellerPOConverter;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 卖家聚合的单表查询、新增及版本校验更新。
 *
 * @author : 李松岩
 * @date : 2026-12-10
 **/
@Repository
public class SellerRepositoryImpl implements SellerRepository {

    private final SellerMapper sellerMapper;

    /** 初始化卖家仓储。 */
    public SellerRepositoryImpl(SellerMapper sellerMapper) {
        this.sellerMapper = sellerMapper;
    }

    /** 按卖家 ID 查询。 */
    @Override
    public Optional<Seller> findById(Long id) {
        return Optional.ofNullable(sellerMapper.selectById(id)).map(SellerPOConverter.INSTANCE::toDomain);
    }

    /** 按关联账号 ID 查询。 */
    @Override
    public Optional<Seller> findByAccountId(Long accountId) {
        SellerPO po = sellerMapper.selectOne(new LambdaQueryWrapper<SellerPO>()
                .eq(SellerPO::getAccountId, accountId));
        return Optional.ofNullable(po).map(SellerPOConverter.INSTANCE::toDomain);
    }

    /** 按姓名、手机号或店铺名模糊查询，并按状态筛选。 */
    @Override
    public PageResult<Seller> page(int page, int size, String keyword, Integer status) {
        LambdaQueryWrapper<SellerPO> query = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            query.and(group -> group.like(SellerPO::getName, keyword)
                    .or().like(SellerPO::getPhone, keyword)
                    .or().like(SellerPO::getShopName, keyword));
        }
        if (status != null) {
            query.eq(SellerPO::getStatus, status);
        }
        query.orderByDesc(SellerPO::getId);
        Page<SellerPO> result = sellerMapper.selectPage(new Page<>(page, size), query);
        List<Seller> sellers = result.getRecords().stream().map(SellerPOConverter.INSTANCE::toDomain).toList();
        return PageResult.of(sellers, result.getTotal(), page, size);
    }

    /** 新增卖家并回填主键、时间及初始版本。 */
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
    }

    /** 应用回调后只写入发生变化的卖家字段。 */
    @Override
    public void update(Long id, Consumer<Seller> consumer) {
        Seller before = findById(id).orElseThrow(() -> new BizException(UserServiceErrorCode.SELLER_NOT_FOUND));
        Seller after = SellerPOConverter.INSTANCE.toDomain(SellerPOConverter.INSTANCE.toPO(before));
        consumer.accept(after);

        SellerInfo beforeInfo = before.getSellerInfo();
        SellerInfo afterInfo = after.getSellerInfo();
        SellerPO changes = new SellerPO();
        changes.setId(id);
        boolean changed = false;
        if (!Objects.equals(beforeInfo.getName(), afterInfo.getName())) {
            changes.setName(afterInfo.getName());
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getPhone(), afterInfo.getPhone())) {
            changes.setPhone(afterInfo.getPhone());
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getShopName(), afterInfo.getShopName())) {
            changes.setShopName(afterInfo.getShopName());
            changed = true;
        }
        if (!Objects.equals(beforeInfo.getStatus(), afterInfo.getStatus())) {
            changes.setStatus(SellerPOConverter.INSTANCE.fromStatus(afterInfo.getStatus()));
            changed = true;
        }
        if (changed && updateAtVersion(changes, before.getVersion()) == 0) {
            throw new BizException(UserServiceErrorCode.CONFLICT);
        }
    }

    /** 按预期版本更新状态，返回影响行数。 */
    @Override
    public int updateStatus(Long id, UserStatusEnum status, Integer expectedVersion) {
        SellerPO changes = new SellerPO();
        changes.setId(id);
        changes.setStatus(status.getCode());
        return updateAtVersion(changes, expectedVersion);
    }

    private int updateAtVersion(SellerPO changes, Integer expectedVersion) {
        changes.setUpdatedAt(System.currentTimeMillis());
        LambdaUpdateWrapper<SellerPO> condition = new LambdaUpdateWrapper<SellerPO>()
                .eq(SellerPO::getId, changes.getId())
                .eq(SellerPO::getVersion, expectedVersion)
                .setSql("version = version + 1");
        return sellerMapper.update(changes, condition);
    }
}
