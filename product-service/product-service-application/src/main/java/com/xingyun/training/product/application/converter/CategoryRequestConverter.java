package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryAttributeBindVO;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesListRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesSaveRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.request.CategoryAttributeBindRequest;
import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目 HTTP 入参转换器：RequestVO -> client Request（§三 Controller 层）；
 * <p> 只做字段搬运，不做业务校验——校验由 @Valid 与领域层负责。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryRequestConverter {

    /** 静态转换器实例。 */
    CategoryRequestConverter INSTANCE = Mappers.getMapper(CategoryRequestConverter.class);

    /**
     * 新增类目 VO 转 client Request。
     */
    CategoryCreateRequest toRequest(CategoryCreateRequestVO vo);

    /**
     * 修改类目 VO 转 client Request。
     */
    CategoryUpdateRequest toRequest(CategoryUpdateRequestVO vo);

    /**
     * 绑定项 VO 转 client Request。
     */
    CategoryAttributeBindRequest toRequest(CategoryAttributeBindVO vo);

    /**
     * 覆盖保存 VO 转 client Request（含绑定项列表）。
     */
    CategoryAttributesSaveRequest toRequest(CategoryAttributesSaveRequestVO vo);

    /**
     * 属性列表查询 VO 转 client Request。
     */
    CategoryAttributesListRequest toRequest(CategoryAttributesListRequestVO vo);
}
