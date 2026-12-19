package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 属性模板仓储实现。
 */
@Repository
public class AttributeTemplateRepositoryImpl
        implements AttributeTemplateRepository {

    private static final int INITIAL_VERSION = 0;

    private final AttributeTemplateMapper mapper;

    /**
     * 构造器注入 Mapper。
     */
    public AttributeTemplateRepositoryImpl(
            AttributeTemplateMapper mapper) {

        this.mapper = mapper;
    }

    /**
     * 新增属性模板，保存后回填主键、时间和版本号。
     */
    @Override
    public AttributeTemplate save(AttributeTemplate template) {

        if (template == null || template.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        AttributeTemplatePO po =
                AttributeTemplatePOConverter.INSTANCE.toPO(template);

        long now = System.currentTimeMillis();

        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(INITIAL_VERSION);

        mapper.insert(po);

        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());

        return template;
    }

    /**
     * 根据主键查询属性模板。
     */
    @Override
    public Optional<AttributeTemplate> findById(Long id) {

        return Optional.ofNullable(mapper.selectById(id))
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    /**
     * 根据类目查询属性模板。
     * categoryId 为空时查询全部模板。
     */
    @Override
    public List<AttributeTemplate> listByCategoryId(
            Long categoryId) {

        LambdaQueryWrapper<AttributeTemplatePO> query =
                new LambdaQueryWrapper<>();

        query.eq(
                categoryId != null,
                AttributeTemplatePO::getCategoryId,
                categoryId
        );

        query.orderByAsc(AttributeTemplatePO::getId);

        return mapper.selectList(query)
                .stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain)
                .toList();
    }

    /**
     * 判断同一类目下是否存在同名属性模板。
     */
    @Override
    public boolean existsByCategoryIdAndName(
            Long categoryId,
            String name) {

        LambdaQueryWrapper<AttributeTemplatePO> query =
                new LambdaQueryWrapper<>();

        query.eq(AttributeTemplatePO::getCategoryId, categoryId);

        query.eq(AttributeTemplatePO::getName, name);

        return mapper.exists(query);
    }
}