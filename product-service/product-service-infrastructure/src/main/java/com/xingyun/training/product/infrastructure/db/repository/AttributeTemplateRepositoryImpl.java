package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.converter.AttributePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性池仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {

    private final AttributeMapper attributeMapper;

    public AttributeTemplateRepositoryImpl(AttributeMapper attributeMapper) {
        this.attributeMapper = attributeMapper;
    }

    /**
     * 按 id 查询属性。
     */
    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        return Optional.ofNullable(attributeMapper.selectById(id)).map(AttributePOConverter.INSTANCE::toDomain);
    }

    /**
     * 按 id 集合批量查询，固定 1 次 IN 查询；空集合直接返回空列表。
     */
    @Override
    public List<AttributeTemplate> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<AttributePO> rows = attributeMapper.selectList(new LambdaQueryWrapper<AttributePO>()
                .in(AttributePO::getId, ids));
        return rows.stream().map(AttributePOConverter.INSTANCE::toDomain).toList();
    }

    /**
     * 属性池列表；keyword 为空时返回全部（前置模糊匹配，按 id 倒序）。
     */
    @Override
    public List<AttributeTemplate> list(String keyword) {
        LambdaQueryWrapper<AttributePO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(AttributePO::getName, keyword);
        }
        wrapper.orderByDesc(AttributePO::getId);
        return attributeMapper.selectList(wrapper).stream()
                .map(AttributePOConverter.INSTANCE::toDomain)
                .toList();
    }

    /**
     * 新增属性并回填主键与审计字段。
     */
    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        AttributePO po = AttributePOConverter.INSTANCE.toPO(template);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        attributeMapper.insert(po);
        template.setId(po.getId());
        template.setCreatedAt(now);
        template.setUpdatedAt(now);
        template.setVersion(po.getVersion());
        return template;
    }

    /**
     * 属性池内是否已存在同名属性。
     */
    @Override
    public boolean existsName(String name, Long excludeId) {
        LambdaQueryWrapper<AttributePO> wrapper = new LambdaQueryWrapper<AttributePO>()
                .eq(AttributePO::getName, name);
        if (excludeId != null) {
            wrapper.ne(AttributePO::getId, excludeId);
        }
        return attributeMapper.selectCount(wrapper) > 0;
    }
}
