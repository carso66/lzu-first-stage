package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.StockDeductionStatus;
import com.xingyun.training.product.domain.model.product.StockDeduction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 覆盖库存记录全部字段、状态与空值转换。 */
class StockDeductionPOConverterTest {
    private final StockDeductionPOConverter converter = StockDeductionPOConverter.INSTANCE;

    @Test
    void shouldRoundTripBothStatesAndEveryField() {
        for (StockDeductionStatus state : StockDeductionStatus.values()) {
            // Arrange
            StockDeduction record = new StockDeduction();
            record.setDeductRequestId("ORDER-101");
            record.setSkuId(101L);
            record.setQuantity(2);
            record.setAccountId(20L);
            record.setBuyerId(7L);
            record.setStatus(state);
            record.setCreatedAt(123L);
            record.setUpdatedAt(456L);
            // Act
            var po = converter.toPO(record);
            var restored = converter.toDomain(po);
            // Assert
            assertEquals(state.name(), po.getStatus());
            assertEquals("ORDER-101", po.getDeductRequestId());
            assertEquals(101L, po.getSkuId());
            assertEquals(2, po.getQuantity());
            assertEquals(20L, po.getAccountId());
            assertEquals(7L, po.getBuyerId());
            assertEquals(123L, po.getCreatedAt());
            assertEquals(456L, po.getUpdatedAt());
            assertEquals(record, restored);
        }
    }

    @Test
    void shouldPreserveNullObjectAndNullableFields() {
        // Arrange / Act / Assert
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
        assertEquals(new StockDeduction(), converter.toDomain(converter.toPO(new StockDeduction())));
    }
}
