package com.xingyun.training.product.server;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

/** 默认未配置直连 URL、也无注册实例时，真实 LoadBalancer/Feign 必须失败关闭。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_ability_no_instance_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "app.user-service.url="
})
class UserAbilityDiscoveryFailureTest {

    /** 注入真实 Provider，验证默认发现模式也能装配，而不是仅 URL 直连能启动。 */
    @Autowired
    private UserAbilityProvider abilities;

    /** 清理测试绑定的请求头，避免影响其他上下文测试。 */
    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 空注册列表不能降级成功，也不能把找不到实例误报为商品不存在。 */
    @Test
    void rejectsMissingServiceInstanceWith503() {
        // Arrange：仅测试发现失败路径，无实际用户实例会收到该测试头。
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer discovery-test-only");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        // Act：真实 Feign 与 LoadBalancer 解析 user-service，但无实例可调用。
        BizException failure = assertThrows(BizException.class,
                () -> abilities.getDefault().currentSeller(10L));
        // Assert：统一依赖故障且不返回虚构身份。
        assertEquals(ErrorCode.USER_SERVICE_UNAVAILABLE.getCode(), failure.getCode());
        assertEquals(ErrorCode.USER_SERVICE_UNAVAILABLE.getMessage(), failure.getMessage());
    }

    /** 没有 HTTP 请求上下文时仍先拒绝，不创建系统身份绕过原 Token 透传。 */
    @Test
    void rejectsMissingRequestBeforeDiscovery() {
        // Arrange：后台本地调用没有原始 Authorization。
        RequestContextHolder.resetRequestAttributes();
        // Act / Assert：缺少登录凭据是 401，而不是自动补凭据后再发现。
        BizException failure = assertThrows(BizException.class,
                () -> abilities.getDefault().currentSeller(10L));
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), failure.getCode());
    }
}
