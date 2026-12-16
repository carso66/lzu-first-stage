package com.xingyun.training.user.infrastructure.port.ability.token;

import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：JwtTokenAbilityImplTest，按 given/when/then 组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class JwtTokenAbilityImplTest {

    private final JwtTokenAbilityImpl tokenAbility =
            new JwtTokenAbilityImpl("training-user-service-secret-key-32bytes!!", 60);

    @Test
    void issueAndParse() {
        // Arrange: setup
        UserContext userContext = new UserContext(1L, 7L, UserTypeEnum.BUYER, "张三");

        // Act: run
        UserContext parsed = tokenAbility.parse(tokenAbility.issue(userContext));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(1L, parsed.getAccountId());
        assertEquals(7L, parsed.getIdentityId());
        assertEquals(UserTypeEnum.BUYER, parsed.getRole());
        assertEquals("张三", parsed.getName());
    }
}
