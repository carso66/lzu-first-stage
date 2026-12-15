package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：ProductStatusEnum 的 code/文案与 from() 解析规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductStatusEnumTest {

    @Test
    void fromParsesKnownCodeIgnoringCase() {
        // Act
        ProductStatusEnum status = ProductStatusEnum.from(" on ");

        // Assert
        assertEquals(ProductStatusEnum.ON, status);
        assertEquals("已上架", status.getMessage());
    }

    @Test
    void fromReturnsNullWhenCodeIsAbsent() {
        // Act & Assert
        assertNull(ProductStatusEnum.from(null));
        assertNull(ProductStatusEnum.from("  "));
    }

    @Test
    void fromThrowsWhenCodeIsIllegal() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> ProductStatusEnum.from("SOLD_OUT"));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_STATUS_INVALID.getCode(), exception.getCode());
    }
}
