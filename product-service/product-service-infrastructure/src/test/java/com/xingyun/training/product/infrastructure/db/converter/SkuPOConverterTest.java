package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SkuPOConverterTest {
    private final SkuPOConverter converter = SkuPOConverter.INSTANCE;

    @Test
    void roundTripsIntegerCentsAndStockAlongsideTheSkuIdentity() {
        Sku sku = new Sku();
        sku.setId(11L);
        sku.setProductId(5L);
        sku.setPrice(new Price(9900L));
        sku.setStock(new Stock(0));
        sku.setStatus(1);

        SkuPO row = converter.toPO(sku);

        assertEquals(9900L, row.getPrice());
        assertEquals(0, row.getStock());
        assertEquals(sku, converter.toDomain(row));
    }

    @Test
    void preservesAbsentRowsAndNullableFieldsDuringMapping() {
        SkuPO empty = new SkuPO();

        Sku sku = converter.toDomain(empty);
        SkuPO mapped = converter.toPO(sku);

        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
        assertNull(sku.getPrice());
        assertNull(sku.getStock());
        assertNull(mapped.getPrice());
        assertNull(mapped.getStock());
    }
}
