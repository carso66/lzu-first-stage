package com.xingyun.training.product.common;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.common.util.JsonUtils;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 枚举严格解析与 JsonUtils 边界测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CommonEnumAndJsonTest {

    @Test
    void parsesOnlyDefinedStatusCodes() {
        assertEquals(CommonStatus.ENABLED, CommonStatus.from(1));
        assertEquals(CommonStatus.DISABLED, CommonStatus.from(0));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> CommonStatus.from(99)).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> CommonStatus.from(null)).getCode());
    }

    @Test
    void parsesOnlyDefinedProductStatuses() {
        assertEquals(ProductStatus.DRAFT, ProductStatus.from("DRAFT"));
        assertEquals(ProductStatus.ON, ProductStatus.from("ON"));
        assertEquals(ProductStatus.OFF, ProductStatus.from("OFF"));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductStatus.from("on")).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductStatus.from("UNKNOWN")).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductStatus.from(null)).getCode());
    }

    @Test
    void jsonRoundTripsAndRejectsMalformedInput() {
        String mapJson = JsonUtils.toJson(Map.of("颜色", "白色"));
        assertEquals("白色", JsonUtils.toMap(mapJson).get("颜色"));
        String listJson = JsonUtils.toJson(List.of("白色", "黑色"));
        assertEquals(List.of("白色", "黑色"), JsonUtils.toList(listJson));

        assertNull(JsonUtils.toJson(null));
        assertNull(JsonUtils.toMap(null));
        assertNull(JsonUtils.toMap(" "));
        assertNull(JsonUtils.toList(""));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> JsonUtils.toMap("not-json")).getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> JsonUtils.toList("not-json")).getCode());
    }
}
