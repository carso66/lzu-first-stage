package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性模板仓储实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {

    private final AttributeTemplateMapper attributeTemplateMapper;

    public AttributeTemplateRepositoryImpl(AttributeTemplateMapper attributeTemplateMapper) {
        this.attributeTemplateMapper = attributeTemplateMapper;
    }

    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        return Optional.ofNullable(attributeTemplateMapper.selectById(id))
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        return attributeTemplateMapper.selectList(new LambdaQueryWrapper<AttributeTemplatePO>()
                        .eq(AttributeTemplatePO::getCategoryId, categoryId))
                .stream().map(AttributeTemplatePOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public boolean existsByName(Long categoryId, String name, Long excludeId) {
        LambdaQueryWrapper<AttributeTemplatePO> wrapper = new LambdaQueryWrapper<AttributeTemplatePO>()
                .eq(AttributeTemplatePO::getCategoryId, categoryId)
                .eq(AttributeTemplatePO::getName, name);
        if (excludeId != null) {
            wrapper.ne(AttributeTemplatePO::getId, excludeId);
        }
        return attributeTemplateMapper.selectCount(wrapper) > 0;
    }

    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);
        if (po == null || po.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        attributeTemplateMapper.insert(po);
        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }
}
