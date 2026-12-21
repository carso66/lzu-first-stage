package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;

/**
 * 商品主表静态转换；不保存、不查询 SKU，完整聚合在领域门面组合。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR,
        uses = ProductAttributesJsonConverter.class)
public interface ProductPOConverter {
    /** MapStruct 编译生成实现，不使用 Spring 注入。 */
    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    /** 复制主表全部字段，明确编码属性和状态，不映射内部 SKU。 */
    @Mapping(target = "attributes", source = "attributes", qualifiedByName = "attributesToJson")
    @Mapping(target = "status", source = "status", qualifiedByName = "productStatusToText")
    ProductPO toPO(Product product);

    /** 读取主表快照，不将其误描述为已经加载完整的 SKU 聚合。 */
    @Mapping(target = "attributes", source = "attributes", qualifiedByName = "jsonToAttributes")
    @Mapping(target = "status", source = "status", qualifiedByName = "textToProductStatus")
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    /** 主表不承载 SKU，先给独立空列表，后续领域门面再一次性补齐。 */
    @AfterMapping
    default void initializeSkus(@MappingTarget Product product) {
        product.setSkus(new ArrayList<>());
    }

    /** 领域对象必须已由规则赋予状态，缺失状态不能借表默认值掩盖。 */
    @Named("productStatusToText")
    default String toStatusText(ProductStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.name();
    }

    /** 存储中的未知、空或大小写错误状态都是内部数据异常，不默认成草稿。 */
    @Named("textToProductStatus")
    default ProductStatus toStatus(String text) {
        if (text == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        try {
            return ProductStatus.valueOf(text);
        } catch (IllegalArgumentException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
