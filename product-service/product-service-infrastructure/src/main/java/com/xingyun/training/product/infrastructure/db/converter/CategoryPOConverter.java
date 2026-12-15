package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目 Domain <-> PO 转换器（MapStruct 静态 INSTANCE，禁 java() 表达式）；
 * <p> 类目的属性关系在 category_attribute 表，由 CategoryRepository 单独读写。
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

    /** 转换为领域对象。 */
    @Mapping(target = "attributes", ignore = true)
    Category toDomain(CategoryPO po);
}
