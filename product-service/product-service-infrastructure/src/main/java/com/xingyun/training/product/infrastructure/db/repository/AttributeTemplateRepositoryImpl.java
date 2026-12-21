package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.BaseEntity;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 属性模板仓储实现。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {

    private final AttributeTemplateMapper attributeTemplateMapper;

    /** 构造注入属性模板 Mapper。 */
    public AttributeTemplateRepositoryImpl(AttributeTemplateMapper attributeTemplateMapper) {
        this.attributeTemplateMapper = attributeTemplateMapper;
    }

    /** 按主键查询属性模板。 */
    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(attributeTemplateMapper.selectById(id))
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    /** 查询全部属性模板，按主键升序排列。 */
    @Override
    public List<AttributeTemplate> findAll() {
        return attributeTemplateMapper.selectList(new LambdaQueryWrapper<AttributeTemplatePO>()
                        .orderByAsc(AttributeTemplatePO::getId))
                .stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain)
                .toList();
    }

    /** 查询指定类目的属性模板，按主键升序排列。 */
    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        if (categoryId == null) {
            return List.of();
        }
        return attributeTemplateMapper.selectList(new LambdaQueryWrapper<AttributeTemplatePO>()
                        .eq(AttributeTemplatePO::getCategoryId, categoryId)
                        .orderByAsc(AttributeTemplatePO::getId))
                .stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain)
                .toList();
    }

    /** 判断指定类目下是否已存在同名属性模板。 */
    @Override
    public boolean existsByCategoryIdAndName(Long categoryId, String name) {
        if (categoryId == null || name == null) {
            return false;
        }
        return attributeTemplateMapper.selectCount(new LambdaQueryWrapper<AttributeTemplatePO>()
                .eq(AttributeTemplatePO::getCategoryId, categoryId)
                .eq(AttributeTemplatePO::getName, name)) > 0;
    }

    /** 新增属性模板并回填主键与审计字段，同类目重名时抛出 409。 */
    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        if (template == null || template.getId() != null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        try {
            attributeTemplateMapper.insert(po);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }
}
