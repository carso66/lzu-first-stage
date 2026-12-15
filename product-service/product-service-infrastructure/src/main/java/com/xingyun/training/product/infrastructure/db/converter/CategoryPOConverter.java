package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p> @description 类目 Domain <-> PO 转换器（MapStruct 静态 INSTANCE，禁 java() 表达式）；
 * <p> 聚合装配（类目 + 属性关系）也在本转换器完成：仓储只负责把两类 PO 查出来，不参与组装。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    /** 转换为 PO（属性关系不在本表）。 */
    CategoryPO toPO(Category category);

    /** 转换为领域对象（不含属性关系）。 */
    @Mapping(target = "attributes", ignore = true)
    Category toDomain(CategoryPO po);

    /**
     * 聚合装配：单个类目 + 其属性关系一起转换为领域对象。
     *
     * @param po        类目 PO
     * @param relations 该类目的属性关系 PO（可为 null 或空）
     */
    default Category toDomain(CategoryPO po, List<CategoryAttributePO> relations) {
        Category category = toDomain(po);
        if (category == null) {
            return null;
        }
        category.setAttributes(toAttributeList(relations));
        return category;
    }

    /**
     * 批量装配：按 categoryId 分组一次后逐条挂到聚合根，避免逐条查询与重复遍历。
     *
     * @param pos       类目 PO 列表
     * @param relations 这批类目的全部属性关系 PO（可为 null 或空）
     */
    default List<Category> toDomainList(List<CategoryPO> pos, List<CategoryAttributePO> relations) {
        if (pos == null || pos.isEmpty()) {
            return List.of();
        }
        Map<Long, List<CategoryAttributePO>> grouped = relations == null
                ? Map.of()
                : relations.stream().collect(Collectors.groupingBy(CategoryAttributePO::getCategoryId));
        List<Category> categories = new ArrayList<>(pos.size());
        for (CategoryPO po : pos) {
            categories.add(toDomain(po, grouped.getOrDefault(po.getId(), List.of())));
        }
        return categories;
    }

    /** 关系 PO 列表转换为领域关系列表；null 视为空集合。 */
    default List<CategoryAttribute> toAttributeList(List<CategoryAttributePO> relations) {
        if (relations == null || relations.isEmpty()) {
            return new ArrayList<>();
        }
        List<CategoryAttribute> attributes = new ArrayList<>(relations.size());
        for (CategoryAttributePO relation : relations) {
            attributes.add(CategoryAttributePOConverter.INSTANCE.toDomain(relation));
        }
        return attributes;
    }

    /** 兜底：无论是否加载关系，聚合根的 attributes 都不能是 null。 */
    @AfterMapping
    default void ensureAttributes(@MappingTarget Category category) {
        if (category.getAttributes() == null) {
            category.setAttributes(new ArrayList<>());
        }
    }
}
