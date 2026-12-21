package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.dto.SkuDTO;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 完整商品聚合转客户端数据；不查询仓储，不暴露 Domain 或持久化元数据。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductConverter {
    /** MapStruct 静态实例，不使用 Spring 注入或 java expression。 */
    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    /** 字段形状保持原有响应，不新增归属、时间或版本的外部字段。 */
    ProductResponse toResponse(Product product);

    /** 转换整页，保留total/page/size和商品页序，复用既有完整规格转换。 */
    PageResult<ProductResponse> toResponsePage(PageResult<Product> page);

    /** 不在转换时筛选、重新排序商品或规格。 */
    List<ProductResponse> toResponses(List<Product> products);

    /** 商品内嵌规格使用名词 DTO，不嵌套另一个接口的 Response。 */
    SkuDTO toSkuDTO(Sku sku);

    /** 内部SKU独立响应复用字段转换；状态/可售性由调用方传入，不在转换器查库或重写规则。 */
    @Mapping(target = "productStatus", source = "productStatus")
    @Mapping(target = "sellable", source = "sellable")
    SkuResponse toSkuResponse(Sku sku, ProductStatus productStatus, boolean sellable);

    /** 保持所有规格和仓储顺序，不过滤禁用或零库存规格。 */
    List<SkuDTO> toSkuDTOs(List<Sku> skus);

    /** 金额保持整数分，内部缺失值对象不能假装免费。 */
    default Long fromPrice(Price price) {
        if (price == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return price.getValue();
    }

    /** 库存保持整数数量，不在转换过程中推导可售或执行扣减。 */
    default Integer fromStock(Stock stock) {
        if (stock == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return stock.getValue();
    }

    /** SKU 自身状态转为 0/1，独立于商品状态。 */
    default Integer fromSkuStatus(CommonStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.getCode();
    }

    /** 商品状态沿用已冻结的 DRAFT/ON/OFF 文本。 */
    default String fromProductStatus(ProductStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.name();
    }
}
