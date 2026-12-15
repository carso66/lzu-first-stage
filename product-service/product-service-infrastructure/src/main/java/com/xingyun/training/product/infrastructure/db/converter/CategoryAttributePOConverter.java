package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.infrastructure.db.entity.CategoryAttributePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目-属性关系 Domain <-> PO 转换器；布尔必填与 tinyint 标记在 default 方法里显式转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryAttributePOConverter {

    /** 静态转换器实例。 */
    CategoryAttributePOConverter INSTANCE = Mappers.getMapper(CategoryAttributePOConverter.class);

    /** 关系转 PO。 */
    @Mapping(target = "requiredFlag", source = "required")
    CategoryAttributePO toPO(CategoryAttribute attribute);

    /** PO 转关系。 */
    @Mapping(target = "required", source = "requiredFlag")
    CategoryAttribute toDomain(CategoryAttributePO po);

    /** 必填布尔转标记：null 视为非必填。 */
    default Integer toRequiredFlag(Boolean required) {
        return Boolean.TRUE.equals(required) ? 1 : 0;
    }

    /** 标记转必填布尔：null 视为非必填。 */
    default Boolean toRequired(Integer flag) {
        return flag != null && flag == 1;
    }
}
