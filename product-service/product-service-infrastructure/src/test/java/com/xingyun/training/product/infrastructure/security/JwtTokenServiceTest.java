package com.xingyun.training.product.infrastructure.security;

import com.xingyun.training.product.common.enums.user.UserTypeEnum;
import com.xingyun.training.product.common.model.LoginUser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：JwtTokenServiceTest，验证 token 中 identityId 与 role 枚举的签发/解析。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class JwtTokenServiceTest {

    private final JwtTokenService jwtTokenService =
            new JwtTokenService("training-product-service-secret-key-32bytes!!", 60);

    @Test
    void issueAndParseShouldKeepIdentityIdAndRoleEnum() {
        // Arrange
        LoginUser loginUser = new LoginUser(100L, 7L, UserTypeEnum.SELLER, "张三");

        // Act
        LoginUser parsed = jwtTokenService.parse(jwtTokenService.issue(loginUser));

        // Assert
        assertEquals(100L, parsed.getAccountId());
        assertEquals(7L, parsed.getIdentityId());
        assertEquals(UserTypeEnum.SELLER, parsed.getRole());
        assertEquals("张三", parsed.getName());
    }
}
