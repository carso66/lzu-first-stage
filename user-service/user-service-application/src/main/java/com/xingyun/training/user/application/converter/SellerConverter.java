package com.xingyun.training.user.application.converter;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.common.domain.dto.seller.SellerDTO;
import com.xingyun.training.user.common.util.MaskUtil;
import com.xingyun.training.user.domain.aggregate.seller.entity.SellerInfo;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.mapstruct.AfterMapping;
import org.mapstruct.BeanMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * <p> @description 卖家对象转换器：Domain -> DTO/Response，手机号脱敏。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface SellerConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    SellerConverter INSTANCE = Mappers.getMapper(SellerConverter.class);

    /** 仅转换可信身份字段；业务有效性必须由调用方先通过领域规则校验。 */
    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.ERROR)
    @Mapping(target = "accountId", source = "accountInfo.accountId")
    @Mapping(target = "sellerId", source = "id")
    CurrentSellerResponse toCurrentResponse(Seller seller);

    /** 将卖家聚合转换为对外响应对象（手机号脱敏）。 */
    @Mapping(target = "sellerId", source = "id")
    @Mapping(target = "accountId", source = "accountInfo.accountId")
    @Mapping(target = "name", source = "sellerInfo.name")
    @Mapping(target = "phone", ignore = true)
    @Mapping(target = "shopName", source = "sellerInfo.shopName")
    @Mapping(target = "status", ignore = true)
    SellerResponse toResponse(Seller seller);

    /** 将卖家聚合转换为内部传输对象（手机号脱敏）。 */
    @Mapping(target = "sellerId", source = "id")
    @Mapping(target = "accountId", source = "accountInfo.accountId")
    @Mapping(target = "name", source = "sellerInfo.name")
    @Mapping(target = "phone", ignore = true)
    @Mapping(target = "shopName", source = "sellerInfo.shopName")
    @Mapping(target = "status", ignore = true)
    SellerDTO toDTO(Seller seller);

    /** 补齐 Response 的脱敏/枚举字段。 */
    @AfterMapping
    default void fillResponse(Seller seller, @MappingTarget SellerResponse response) {
        SellerInfo info = seller.getSellerInfo();
        if (info != null) {
            response.setPhone(MaskUtil.maskPhone(info.getPhone()));
            response.setStatus(info.getStatus() == null ? null : info.getStatus().getCode());
        }
    }

    /** 补齐 DTO 的脱敏/枚举字段。 */
    @AfterMapping
    default void fillDTO(Seller seller, @MappingTarget SellerDTO dto) {
        SellerInfo info = seller.getSellerInfo();
        if (info != null) {
            dto.setPhone(MaskUtil.maskPhone(info.getPhone()));
            dto.setStatus(info.getStatus() == null ? null : info.getStatus().getCode());
        }
    }
}
