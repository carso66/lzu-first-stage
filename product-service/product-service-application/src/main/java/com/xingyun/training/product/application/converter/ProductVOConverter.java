package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.product.SkuVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.dto.SkuDTO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/** 客户端响应转 HTTP VO，所有规格原样保留，不附加发布资格检查。 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductVOConverter {
    /** 使用项目约定的静态实例，不依赖 Spring 注入。 */
    ProductVOConverter INSTANCE = Mappers.getMapper(ProductVOConverter.class);

    /** 属性和嵌套规格独立复制，防止跨层共享可变引用。 */
    ProductResponseVO toVO(ProductResponse response);

    /** 保留准确的分页元数据，列表元素及嵌套 SKU 复用独立 VO 转换。 */
    PageResult<ProductResponseVO> toVOPage(PageResult<ProductResponse> response);

    /** 六字段完整映射，不过滤禁用或零库存规格。 */
    SkuVO toSkuVO(SkuDTO dto);

    /** 内部接口八字段完整复制，保留调用方已计算的可售性，不在VO层重复业务公式。 */
    SkuResponseVO toSkuResponseVO(SkuResponse response);
}
