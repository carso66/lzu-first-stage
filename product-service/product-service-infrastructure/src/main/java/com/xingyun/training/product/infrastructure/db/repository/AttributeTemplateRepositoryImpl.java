package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {
    private final AttributeTemplateMapper mapper;

    public AttributeTemplateRepositoryImpl(AttributeTemplateMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        QueryWrapper<AttributeTemplatePO> query = new QueryWrapper<AttributeTemplatePO>()
                .orderByAsc("id");
        if (categoryId != null) {
            query.eq("category_id", categoryId);
        }
        return mapper.selectList(query).stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain).toList();
    }

    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        long now = System.currentTimeMillis();
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        mapper.insert(po);
        template.setId(po.getId());
        template.setCreatedAt(now);
        template.setUpdatedAt(now);
        template.setVersion(0);
        return template;
    }

    @Override
    public boolean existsName(Long categoryId, String name) {
        return mapper.selectCount(new QueryWrapper<AttributeTemplatePO>()
                .eq("category_id", categoryId).eq("name", name)) > 0;
    }
}
