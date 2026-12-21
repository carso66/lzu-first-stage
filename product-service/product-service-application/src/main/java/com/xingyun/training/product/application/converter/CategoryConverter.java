package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;


/**
 * 将类目领域对象转换为接口响应（将领域层的 category聚合根对象转换成接口层的 CategoryResponse 响应对象
 */
@Mapper(
        builder = @Builder(disableBuilder = true),
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CategoryConverter {

    /** 通过静态实例使用，不交给 Spring 注入。 */
    CategoryConverter INSTANCE =
            Mappers.getMapper(CategoryConverter.class);

    /**
     * 转换新增结果
     * 单个类目没有组装子节点，保留响应中默认的空 children 列表。
     */
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);

    /** 将业务状态转换为响应中的整数状态码 */
    default Integer fromStatus(CommonStatus status) {
        return status == null ? null: status.getCode();
    }
}
