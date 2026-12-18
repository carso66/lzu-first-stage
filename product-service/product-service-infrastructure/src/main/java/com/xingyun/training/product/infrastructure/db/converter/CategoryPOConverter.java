package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目 Domain 与 PO 转换器（MapStruct 静态实例）。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    /** 领域对象转换为持久化对象。 */
    CategoryPO toPO(Category category);

    /** 持久化对象转换为领域对象。 */
    Category toDomain(CategoryPO po);

    /** 将启停状态枚举转换为整型状态码。 */
    default Integer fromStatus(CommonStatusEnum status) {
        return status == null ? null : status.getCode();
    }

    /** 将整型状态码转换为启停状态枚举。 */
    default CommonStatusEnum toStatus(Integer code) {
        return code == null ? null : CommonStatusEnum.from(code);
    }
}
