package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将 SKU 及所属商品响应转换为支付域规格资料。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductRpcConverter {

    /** 静态转换器实例。 */
    ProductRpcConverter INSTANCE = Mappers.getMapper(ProductRpcConverter.class);

    /** 将每个 SKU 的成交候选信息与商品名称和上架状态合并。 */
    @Mapping(target = "skuId", source = "sku.id")
    @Mapping(target = "status", source = "sku.status")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "productStatus", source = "product.status")
    SkuInfo toSkuInfo(SkuResponse sku, ProductResponse product);

    /** 按商品服务状态契约转换上架状态，未知状态视为上游响应异常。 */
    default Integer toProductStatus(String code) {
        return switch (code) {
            case String status when ProductStatusEnum.ON.name().equals(status) -> SkuInfo.PRODUCT_ON_SHELF;
            case String status when ProductStatusEnum.DRAFT.name().equals(status)
                    || ProductStatusEnum.OFF.name().equals(status) -> SkuInfo.PRODUCT_NOT_ON_SHELF;
            case null, default -> throw new BizException(PayServiceErrorCode.INTERNAL_ERROR);
        };
    }
}
