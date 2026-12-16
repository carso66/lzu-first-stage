package com.xingyun.training.user.server;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.client.facade.AccountFacade;
import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description Spring 上下文集成测试：UserServiceApplicationTests，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest
class UserServiceApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void coreBeansAreWired() {
        // Arrange
        ApplicationContext context = applicationContext;

        // Act
        AccountFacade accountFacade = context.getBean(AccountFacade.class);
        BuyerFacade buyerFacade = context.getBean(BuyerFacade.class);
        TokenAbilityProvider tokenAbilityProvider = context.getBean(TokenAbilityProvider.class);
        PasswordAbilityProvider passwordAbilityProvider = context.getBean(PasswordAbilityProvider.class);

        // Assert
        assertNotNull(accountFacade);
        assertNotNull(buyerFacade);
        assertNotNull(tokenAbilityProvider.getDefault());
        assertNotNull(passwordAbilityProvider.getDefault());
        assertTrue(passwordAbilityProvider.getDefault().matches(
                "123456", passwordAbilityProvider.getDefault().encode("123456")));
    }

    @Test
    void tokenAbilityIssueAndParseRoundTrip() {
        // Arrange
        TokenAbility tokenAbility = applicationContext.getBean(TokenAbilityProvider.class).getDefault();
        UserContext origin = new UserContext(100L, 200L, UserTypeEnum.BUYER, "张三");

        // Act
        String token = tokenAbility.issue(origin);
        UserContext parsed = tokenAbility.parse(token);

        // Assert
        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals(100L, parsed.getAccountId());
        assertEquals(200L, parsed.getIdentityId());
        assertEquals(UserTypeEnum.BUYER, parsed.getRole());
        assertEquals("张三", parsed.getName());
    }
}
