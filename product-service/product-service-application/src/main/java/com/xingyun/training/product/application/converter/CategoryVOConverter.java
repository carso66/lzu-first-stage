package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.response.CategoryResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;
import java.util.List;

/**
 * 类目 HTTP 响应转换器（内部响应对象 --> HTTP 响应对象）
 *
 * @author 令小刚
 * @date 2026-12-17
 */
@Mapper(
        builder = @Builder(disableBuilder = true),
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CategoryVOConverter {

    /** 使用静态实例，不交给 Spring 注入 。 */
    CategoryVOConverter INSTANCE =
            Mappers.getMapper(CategoryVOConverter.class);

    /** 转换类目响应，同时转换 children 中的子节点 */
    CategoryResponseVO toVO(CategoryResponse response);

    /**
     * 将顶级结点列表转换为 HTTP 响应列表，同时转换各级 children
     *
     * @param responses 查询返回的类目树
     * @return HTTP 类目树
     */
    List<CategoryResponseVO> toVOList(List<CategoryResponse> responses);
}