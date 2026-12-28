package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.StockDeduction;
import com.xingyun.training.product.infrastructure.db.entity.StockDeductionPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/** 库存记录的领域对象与 PO 转换。 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface StockDeductionPOConverter {
    StockDeductionPOConverter INSTANCE = Mappers.getMapper(StockDeductionPOConverter.class);
    StockDeductionPO toPO(StockDeduction deduction);
    StockDeduction toDomain(StockDeductionPO po);
}
