package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributePO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 属性池 Domain <-> PO 转换器；options 列表与 JSON 文本在 default 方法里转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface AttributePOConverter {

    /** 静态转换器实例。 */
    AttributePOConverter INSTANCE = Mappers.getMapper(AttributePOConverter.class);

    /** 转换为 PO。 */
    AttributePO toPO(AttributeTemplate template);

    /** 转换为领域对象。 */
    AttributeTemplate toDomain(AttributePO po);

    /** 可选值列表转 JSON。 */
    default String fromOptions(List<String> options) {
        return JsonCodec.writeList(options);
    }

    /** JSON 转可选值列表。 */
    default List<String> toOptions(String json) {
        return JsonCodec.readList(json);
    }

    /** 规格维度布尔转标记：null 视为否。 */
    default Integer toDimensionFlag(Boolean skuDimension) {
        return Boolean.TRUE.equals(skuDimension) ? 1 : 0;
    }

    /** 标记转规格维度布尔：null 视为否。 */
    default Boolean toSkuDimension(Integer flag) {
        return flag != null && flag == 1;
    }
}
