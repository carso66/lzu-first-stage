package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目 Domain <-> PO 转换器（MapStruct）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    CategoryPO toPO(Category category);

    Category toDomain(CategoryPO po);

    default Integer fromStatus(CommonStatus status) {
        return status == null ? null : status.getCode();
    }

    default CommonStatus toStatus(Integer code) {
        return code == null ? null : CommonStatus.from(code);
    }
}
