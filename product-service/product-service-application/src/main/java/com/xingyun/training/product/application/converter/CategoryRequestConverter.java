package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 类目入参转换器：Request -> Domain，按 D21 在 CmdFacadeImpl 内使用；
 * <p> 静态 INSTANCE，禁止 componentModel=spring（§三）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryRequestConverter {

    /** 静态转换器实例。 */
    CategoryRequestConverter INSTANCE = Mappers.getMapper(CategoryRequestConverter.class);

    /**
     * 新增类目请求转领域对象：level / status 由领域门面补齐。
     */
    Category toDomain(CategoryCreateRequest request);

    /**
     * 修改类目请求转领域对象：null 字段表示不修改。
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
}
