package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 类目 HTTP 请求转换器（负责 HTTP 请求对象 --> 内部请求对象）
 *
 * @author 令小刚
 * @date 2026-12-17
 */
@Mapper(
        builder = @Builder(disableBuilder = true),
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CategoryRequestConverter {

    /** 使用静态实例，不交给 Spring 注入 */
    CategoryRequestConverter INSTANCE =
            Mappers.getMapper(CategoryRequestConverter.class);

    /** 将 HTTP 创建参数转换为内部接口请求 */
    CategoryCreateRequest toRequest(CategoryCreateRequestVO vo);

    /** 只复制修改字段，保留 null 与 0 的区别，不在转换时填充创建默认值。 */
    CategoryUpdateRequest toRequest(CategoryUpdateRequestVO vo);
}

