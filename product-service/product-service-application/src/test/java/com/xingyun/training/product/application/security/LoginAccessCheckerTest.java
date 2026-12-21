package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** 登录访问检查的纯单元测试，不启动 Spring，不依赖数据库或用户服务。 */
class LoginAccessCheckerTest {

    private final LoginAccessChecker checker = new LoginAccessChecker();

    /** 测试前后都清理 ThreadLocal，确保身份互不影响。 */
    @BeforeEach
    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 登录卖家通过；此处编号是账号编号，不转换或推测真实 sellerId。 */
    @Test
    void allowsSeller() {
        // Arrange：模拟拦截器已经验证并保存的登录用户。
        LoginUser user = new LoginUser(101L, 101L, "SELLER", "测试卖家");
        UserContext.set(user);

        // Act + Assert：检查过程不改写登录对象。
        assertDoesNotThrow(checker::requireSeller);
        assertSame(user, UserContext.get());
    }

    /** 缺少上下文时返回未登录，不能默认放行。 */
    @Test
    void rejectsMissingLogin() {
        // Arrange：由前置方法保证没有登录态。

        // Act：触发身份检查。
        BizException exception = assertThrows(BizException.class, checker::requireSeller);

        // Assert：未登录与无权限要区分。
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), exception.getCode());
    }

    /** 仅接受契约定义的 SELLER，不对空值或未知角色进行宽松回退。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"BUYER", "ADMIN", "seller", " SELLER "})
    void rejectsNonSellerRole(String role) {
        // Arrange：有登录对象，但角色不符合要求。
        UserContext.set(new LoginUser(202L, 202L, role, "测试用户"));

        // Act：不根据名字、编号或字符串包含关系猜测角色。
        BizException exception = assertThrows(BizException.class, checker::requireSeller);

        // Assert：统一返回无权限。
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }
}
