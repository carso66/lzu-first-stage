package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/** HTTP 输入转客户端契约，仅复制数据，不替领域设置默认值或执行规范化。 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductRequestConverter {
    /** 编译期静态转换器，保持项目现有风格。 */
    ProductRequestConverter INSTANCE = Mappers.getMapper(ProductRequestConverter.class);

    /** 独立复制属性 Map、规格 List 及每个内嵌规格。 */
    ProductCreateRequest toRequest(ProductCreateRequestVO vo);

    /** 五个查询字段完整复制，HTTP VO 不直接进入应用查询契约。 */
    ProductPageRequest toPageRequest(ProductPageRequestVO vo);

    /** 保留 null 状态供领域处理，价格不经过浮点类型。 */
    SkuRequest toSkuRequest(SkuRequestVO vo);

    /** 只复制扣减数量，不默认补1、不修改库存或追加身份字段。 */
    StockDeductRequest toStockDeductRequest(StockDeductRequestVO vo);
}
