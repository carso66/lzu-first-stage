package com.xingyun.training.user.application.facade.impl.seller;

import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.util.ResponseUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** 当前卖家 Facade 薄转发测试：只包装查询结果，不混入写操作或吞掉失败。 */
@ExtendWith(MockitoExtension.class)
class CurrentSellerFacadeTest {

    /** 写门面不应参与当前身份查询。 */
    @Mock
    private SellerCmdFacade cmd;

    /** 模拟已完成的查询用例，单独验证对外门面的路由。 */
    @Mock
    private SellerQueryFacade query;

    /** 被测门面没有 HTTP 注解，不代表新增 Controller 已接通。 */
    private SellerFacadeImpl facade;

    /** 每组使用独立门面和 Mock。 */
    @BeforeEach
    void setUp() {
        facade = new SellerFacadeImpl(cmd, query);
    }

    /** 统一包装成功结果，只调用一次查询。 */
    @Test
    void wrapsCurrentIdentityWithoutCallingCommands() {
        // Arrange：精简响应由查询用例生成。
        CurrentSellerResponse identity = new CurrentSellerResponse();
        identity.setAccountId(10L);
        identity.setSellerId(200L);
        when(query.current()).thenReturn(identity);

        // Act：调用本地 Facade 方法。
        ApiResponse<CurrentSellerResponse> response = facade.current();

        // Assert：沿用项目 code/message，不重复转换、不查询或修改其他数据。
        assertEquals(ResponseUtil.SUCCESS_CODE, response.getCode());
        assertEquals(ResponseUtil.SUCCESS_MESSAGE, response.getMessage());
        assertSame(identity, response.getData());
        verify(query).current();
        verifyNoMoreInteractions(query);
        verifyNoInteractions(cmd);
    }

    /** 认证与权限失败继续抛出，由后续统一异常处理层映射 HTTP。 */
    @ParameterizedTest
    @EnumSource(value = UserServiceErrorCode.class, names = {"UNAUTHORIZED", "FORBIDDEN"})
    void preservesIdentityRejection(UserServiceErrorCode errorCode) {
        // Arrange：查询未返回成功身份。
        BizException failure = new BizException(errorCode);
        when(query.current()).thenThrow(failure);

        // Act / Assert：不能包装成 code=0 的空响应，也不能转去执行写操作。
        assertSame(failure, assertThrows(BizException.class, () -> facade.current()));
        verifyNoInteractions(cmd);
    }

    /** 技术故障同样不能降级为成功。 */
    @Test
    void preservesTechnicalFailure() {
        // Arrange：模拟查询内部技术错误。
        IllegalStateException failure = new IllegalStateException("测试用查询失败");
        when(query.current()).thenThrow(failure);

        // Act / Assert：保留原故障，便于统一错误处理与排查。
        assertSame(failure, assertThrows(IllegalStateException.class, () -> facade.current()));
        verifyNoInteractions(cmd);
    }
}
