package com.xingyun.training.product.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.infrastructure.db.converter.AttributeTemplatePOConverter;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 读写属性模板表，把数据库记录转换成业务代码使用的对象。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@Repository
@RequiredArgsConstructor
public class AttributeTemplateRepositoryImpl implements AttributeTemplateRepository {

    /** 执行属性模板表的查询和插入。 */
    private final AttributeTemplateMapper attributeTemplateMapper;

    /**
     * 按模板 ID 查一条记录，找到后把选项和状态还原成领域对象里的类型。
     *
     * @param id 模板 ID
     * @return 找到的模板，查不到时返回 Optional.empty()
     */
    @Override
    public Optional<AttributeTemplate> findById(Long id) {
        return Optional.ofNullable(attributeTemplateMapper.selectById(id))
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain);
    }

    /**
     * 查询所有类目的属性模板。
     *
     * @return 按 ID 排列的模板，没有记录时返回空列表
     */
    @Override
    public List<AttributeTemplate> findAll() {
        return list(new LambdaQueryWrapper<>());
    }

    /**
     * 只查指定类目下的模板，例如查询 T 恤类目下的颜色和尺码。
     *
     * @param categoryId 类目 ID
     * @return 该类目的模板，没有记录时返回空列表
     */
    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        return list(new LambdaQueryWrapper<AttributeTemplatePO>()
                .eq(AttributeTemplatePO::getCategoryId, categoryId));
    }

    /**
     * 检查这个类目里是否已有同名模板。其他类目可以使用同一个名字。
     *
     * @param categoryId 类目 ID
     * @param name 要检查的模板名称
     * @return 当前类目已有同名模板时返回 true
     */
    @Override
    public boolean existsByCategoryIdAndName(Long categoryId, String name) {
        return attributeTemplateMapper.exists(new LambdaQueryWrapper<AttributeTemplatePO>()
                .eq(AttributeTemplatePO::getCategoryId, categoryId)
                .eq(AttributeTemplatePO::getName, name));
    }

    /**
     * 保存一条新模板，并把数据库生成的 ID 写回传入的对象。
     *
     * @param template 尚未分配 ID 的模板
     * @return 带有 ID、创建时间、更新时间和初始版本的模板
     */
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
        if (attributeTemplateMapper.insert(po) != 1 || po.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        template.setId(po.getId());
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }

    /** 全部查询和按类目查询都按 ID 排序，再逐条转成领域对象。 */
    private List<AttributeTemplate> list(LambdaQueryWrapper<AttributeTemplatePO> query) {
        return attributeTemplateMapper.selectList(query.orderByAsc(AttributeTemplatePO::getId))
                .stream()
                .map(AttributeTemplatePOConverter.INSTANCE::toDomain)
                .toList();
    }
}
