package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 类目领域对象与数据库对象转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    CategoryPOConverter INSTANCE =
            Mappers.getMapper(CategoryPOConverter.class);

    /** 领域对象转换为数据库对象 */
    CategoryPO toPO(Category category);

    /** 数据库对象转换为领域对象 */
    Category toDomain(CategoryPO po);

    /** 状态枚举转换为数据库数值 */
    default Integer fromStatus(CommonStatus status) {
        return status == null ? null : status.getCode();
    }

    /** 数据库数值转换为状态枚举 */
    default CommonStatus toStatus(Integer code) {
        return code == null ? null : CommonStatus.from(code);
    }
}