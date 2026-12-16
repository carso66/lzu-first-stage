package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateListRequestVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 属性池 HTTP 入参转换器：RequestVO -> client Request。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributeTemplateRequestConverter {

    /** 静态转换器实例。 */
    AttributeTemplateRequestConverter INSTANCE = Mappers.getMapper(AttributeTemplateRequestConverter.class);

    /**
     * 新增属性 VO 转 client Request。
     */
    AttributeTemplateCreateRequest toRequest(AttributeTemplateCreateRequestVO vo);

    /**
     * 属性池列表 VO 转 client Request。
     */
    AttributeTemplateListRequest toRequest(AttributeTemplateListRequestVO vo);
}
