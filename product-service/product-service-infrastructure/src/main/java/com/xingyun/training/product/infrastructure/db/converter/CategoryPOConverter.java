package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;

import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 类目领域对象与数据库对象的转换器
 * @author 令小刚
 * @date 2026-12-16
 */
@Mapper(
        builder = @Builder(disableBuilder = true),
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CategoryPOConverter {

    /** 静态转换器示例。*/
    CategoryPOConverter INSTANCE =
            Mappers.getMapper(CategoryPOConverter.class);

    /** 将领域对象转换为数据库对象 */
    CategoryPO toPO(Category category);  // 没有方法体：MapStruct 会根据字段名称和类型，在编译时生成实现

    /** 将数据库对象转换成领域对象 */
    Category toDomain(CategoryPO po);

    /** 将领域对象转换为数据库状态码 */
    default Integer fromStatus(CommonStatus status) {
        return status == null ? null : status.getCode();
    }

    /** 将数据库状态码转换成领域对象 */
    default CommonStatus toStatus(Integer code) {
        if (code == null) {
            return null;
        }

        for (CommonStatus status: CommonStatus.values()) {
            if (code.equals(status.getCode())) {
                return status;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR);
    }


}
