package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 类目对象转换器：Domain <-> client 契约（Request 进、Response 出）；
 * <p> 静态 INSTANCE，禁止 componentModel=spring（§三）；children 不在这里组装，交由 QueryFacade。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryConverter {

    /** 静态转换器实例。 */
    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    /**
     * 新增请求转领域对象：level / status 由领域门面补齐。
     */
    Category toDomain(CategoryCreateRequest request);

    /**
     * 修改请求转领域对象：null 字段表示不修改。
     */
    Category toDomain(CategoryUpdateRequest request);

    /**
     * 绑定项转关系实体：categoryId 由领域门面统一回填。
     */
    @Mapping(target = "categoryId", ignore = true)
    CategoryAttribute toDomain(CategoryAttributeBindRequest request);

    /**
     * 批量绑定项转关系实体列表。
     */
    List<CategoryAttribute> toAttributeList(List<CategoryAttributeBindRequest> requests);

    /**
     * 类目聚合转响应对象（不含子节点）。
     */
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);
}
