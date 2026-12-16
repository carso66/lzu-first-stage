package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 属性模板响应 VO 转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateVOConverter {

    /** 静态转换器实例。 */
    AttributeTemplateVOConverter INSTANCE = Mappers.getMapper(AttributeTemplateVOConverter.class);

    /** 新增属性模板。 */
    ApiResponse<AttributeTemplateResponseVO> toResponse(ApiResponse<AttributeTemplateResponse> response);

    /** 按类目查询属性模板。 */
    ApiResponse<List<AttributeTemplateResponseVO>> toListResponse(ApiResponse<List<AttributeTemplateResponse>> response);
}
