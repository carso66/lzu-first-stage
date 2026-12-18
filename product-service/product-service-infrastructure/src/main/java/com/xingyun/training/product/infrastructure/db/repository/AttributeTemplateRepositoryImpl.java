package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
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
 * @date : 2026-12-16
 **/
@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {

    private static final int INITIAL_VERSION = 0;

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
        List<AttributeTemplatePO> list = attributeTemplateMapper.selectList(
                new LambdaQueryWrapper<AttributeTemplatePO>()
                        .eq(AttributeTemplatePO::getCategoryId, categoryId)
                        .orderByAsc(AttributeTemplatePO::getId));
        return list.stream().map(AttributeTemplatePOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public List<AttributeTemplate> findAll() {
        List<AttributeTemplatePO> list = attributeTemplateMapper.selectList(
                new LambdaQueryWrapper<AttributeTemplatePO>().orderByAsc(AttributeTemplatePO::getId));
        return list.stream().map(AttributeTemplatePOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public boolean existsByCategoryIdAndName(Long categoryId, String name) {
        Long count = attributeTemplateMapper.selectCount(new LambdaQueryWrapper<AttributeTemplatePO>()
                .eq(AttributeTemplatePO::getCategoryId, categoryId)
                .eq(AttributeTemplatePO::getName, name));
        return count != null && count > 0;
    }

    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);
        long now = System.currentTimeMillis();
        po.setId(null);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);
        attributeTemplateMapper.insert(po);
        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }
}
