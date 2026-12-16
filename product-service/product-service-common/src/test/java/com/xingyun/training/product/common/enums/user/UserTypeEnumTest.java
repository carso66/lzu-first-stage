package com.xingyun.training.product.common.enums.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：UserTypeEnumTest，验证本地身份类型枚举与 token role 文本的解析。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserTypeEnumTest {

    @Test
    void shouldParseBuyerAndSellerCaseInsensitively() {
        assertEquals(UserTypeEnum.BUYER, UserTypeEnum.from("buyer"));
        assertEquals(UserTypeEnum.SELLER, UserTypeEnum.from(" SELLER "));
    }

    @Test
    void shouldRejectBlankOrUnknownRole() {
        BizException blank = assertThrows(BizException.class, () -> UserTypeEnum.from(" "));
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(), blank.getCode());

        BizException unknown = assertThrows(BizException.class, () -> UserTypeEnum.from("ADMIN"));
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(), unknown.getCode());
    }
}
