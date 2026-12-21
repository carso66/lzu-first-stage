package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * 类目 Domain <-> PO 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryPOConverter {

    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    @Mapping(target = "status", source = "status.code")
    CategoryPO toPO(Category category);

    @Mapping(target = "status", source = "status")
    Category toDomain(CategoryPO po);

    default CommonStatus toStatus(Integer code) {
        return code == null ? null : CommonStatus.from(code);
    }
}
