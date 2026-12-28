package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectReader;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * 在商品领域对象和 product 表的一条记录之间转换。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    /** MapStruct 生成的转换器实例，由商品仓储直接使用。 */
    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    /** 把商品属性的 JSON 对象读成属性名和属性值的映射。 */
    ObjectReader ATTRIBUTES_READER = PersistenceJson.readerFor(new TypeReference<Map<String, String>>() {});

    /**
     * 把商品转成可入库的对象。
     *
     * @param product 要保存的商品
     * @return 对应的数据库对象，传入 null 时返回 null
     */
    ProductPO toPO(Product product);

    /**
     * 把商品表里查到的一行还原成领域对象。需要 SKU 时，由调用方查 SKU 表后组装。
     *
     * @param po 从数据库查到的商品
     * @return 对应的领域对象，传入 null 时返回 null
     */
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    /**
     * 把属性名和属性值保存成 JSON。例如面料为纯棉时，保存一个键值对。
     *
     * @param attributes 商品的属性
     * @return 写入 attributes 列的 JSON 文本，空映射写成 {}
     */
    default String attributesToJson(Map<String, String> attributes) {
        return PersistenceJson.write(attributes, "商品属性无法保存为 JSON");
    }

    /**
     * 把查到的商品属性 JSON 读回属性映射。
     *
     * @param json 数据库中的商品属性文本
     * @return 属性名到属性值的映射，数据库中的 null 保持为空
     */
    default Map<String, String> attributesFromJson(String json) {
        return PersistenceJson.read(ATTRIBUTES_READER, json, "商品属性无法从 JSON 读取");
    }

    /**
     * 把商品状态写成数据库里的 DRAFT、ON 或 OFF。
     *
     * @param status 商品的领域状态
     * @return 数据库里的状态文本
     */
    default String statusToText(ProductStatus status) {
        return status == null ? null : status.name();
    }

    /**
     * 把数据库保存的状态文本转回商品状态枚举。
     *
     * @param text 数据库里的状态文本
     * @return 对应的商品状态，传入 null 时返回 null
     * @throws BizException 数据库里的状态无法识别时抛出
     */
    default ProductStatus statusFromText(String text) {
        if (text == null) {
            return null;
        }
        try {
            return ProductStatus.valueOf(text);
        } catch (IllegalArgumentException exception) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR, "商品状态数据无法识别");
            error.initCause(exception);
            throw error;
        }
    }
}
