package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** 属性模板仓储：负责单表读写、对象转换和元数据，不负责权限或跨聚合业务规则。 */
@Repository
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {
    private final AttributeTemplateMapper attributeTemplateMapper;

    public AttributeTemplateRepositoryImpl(AttributeTemplateMapper attributeTemplateMapper) {
        this.attributeTemplateMapper = attributeTemplateMapper;
    }

    /** 不存在时保留 Optional.empty()，是否报业务异常由用例决定。 */
    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        return Optional.ofNullable(attributeTemplateMapper.selectById(id))
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    /** 一次查询：null 表示全部，非 null 精确筛选；显式按 id 升序保证稳定顺序。 */
    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        LambdaQueryWrapper<AttributeTemplatePO> query = new LambdaQueryWrapper<>();
        query.eq(categoryId != null, AttributeTemplatePO::getCategoryId, categoryId)
                .orderByAsc(AttributeTemplatePO::getId);
        return attributeTemplateMapper.selectList(query).stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain)
                .toList();
    }

    /** 仅新增；先插入独立 PO，成功后才把生成编号、时间和初始版本回填到原聚合。 */
    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        if (template == null || template.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        AttributeTemplatePO po = AttributeTemplatePOConverter.INSTANCE.toPO(template);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        attributeTemplateMapper.insert(po);

        // 插入失败时不会执行到这里，不把尚未持久化的元数据留在调用方对象上。
        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }

    /** 只比较同一类目与已规范化名称；并发竞争最终由数据库唯一索引兜底。 */
    @Override
    public boolean existsByCategoryIdAndName(Long categoryId, String name) {
        LambdaQueryWrapper<AttributeTemplatePO> query = new LambdaQueryWrapper<>();
        query.eq(AttributeTemplatePO::getCategoryId, categoryId)
                .eq(AttributeTemplatePO::getName, name);
        return attributeTemplateMapper.selectCount(query) > 0;
    }
}
