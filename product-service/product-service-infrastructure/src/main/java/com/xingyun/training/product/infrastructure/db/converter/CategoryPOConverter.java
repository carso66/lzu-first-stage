package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CategoryPOConverter {
    CategoryPOConverter INSTANCE = Mappers.getMapper(CategoryPOConverter.class);

    @Mapping(target = "status", source = "status", qualifiedByName = "statusCode")
    CategoryPO toPO(Category source);

    @Mapping(target = "status", source = "status", qualifiedByName = "statusValue")
    Category toDomain(CategoryPO source);

    @org.mapstruct.Named("statusCode")
    default Integer statusCode(CommonStatus status) {
        return status == null ? null : status.getCode();
    }

    @org.mapstruct.Named("statusValue")
    default CommonStatus statusValue(Integer status) {
        return status == null ? null : CommonStatus.from(status);
    }
}
