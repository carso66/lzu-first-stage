package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * SKU 静态双向转换；严格区分持久化脏值和客户端参数错误。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SkuPOConverter {
    /** 编译时生成实现，不 Mock、不通过 Spring 注入。 */
    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    /** 复制全部字段，将价格和库存值对象展开为整数列。 */
    SkuPO toPO(Sku sku);

    /** 先识别非法存储值，再构造值对象，不将坏数据误报为请求参数错误。 */
    Sku toDomain(SkuPO po);

    /** 已构造的 SKU 不应缺价格，缺失属于内部对象错误。 */
    default Long fromPrice(Price price) {
        if (price == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return price.getValue();
    }

    /** 零价合法，null 和负数是持久化异常，不能默认成免费。 */
    default Price toPrice(Long value) {
        if (value == null || value < 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return Price.of(value);
    }

    /** 已构造的 SKU 不应缺库存，不借数据库默认值补齐。 */
    default Integer fromStock(Stock stock) {
        if (stock == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return stock.getValue();
    }

    /** 零库存合法；不在转换器内执行库存扣减。 */
    default Stock toStock(Integer value) {
        if (value == null || value < 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return Stock.of(value);
    }

    /** 新建 SKU 的默认状态由领域规则决定，持久化转换不再次猜默认值。 */
    default Integer fromStatus(CommonStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.getCode();
    }

    /** SKU 状态只接受明确的 0/1；不沿用 CommonStatus.from 的宽松回退。 */
    default CommonStatus toStatus(Integer value) {
        if (value != null && value == CommonStatus.ENABLED.getCode()) {
            return CommonStatus.ENABLED;
        }
        if (value != null && value == CommonStatus.DISABLED.getCode()) {
            return CommonStatus.DISABLED;
        }
        throw new BizException(ErrorCode.INTERNAL_ERROR);
    }
}
