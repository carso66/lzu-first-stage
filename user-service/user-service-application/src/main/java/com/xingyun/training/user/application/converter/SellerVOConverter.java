package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.application.domain.response.seller.SellerResponseVO;
import com.xingyun.training.user.application.domain.response.seller.CurrentSellerResponseVO;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 卖家 Response -> ResponseVO 转换器。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface SellerVOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    SellerVOConverter INSTANCE = Mappers.getMapper(SellerVOConverter.class);

    /** 将卖家响应 DTO 转换为卖家响应 VO。 */
    SellerResponseVO toVO(SellerResponse response);

    /** 当前有效卖家只转换两个身份编号，与普通详情 VO 保持隔离。 */
    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.ERROR)
    @Mapping(target = "accountId", source = "accountId")
    @Mapping(target = "sellerId", source = "sellerId")
    CurrentSellerResponseVO toCurrentVO(CurrentSellerResponse response);
}
