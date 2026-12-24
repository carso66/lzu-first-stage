package com.xingyun.training.user.application.facade.impl.buyer;

import com.xingyun.training.user.application.facade.cmd.BuyerCmdFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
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

/** 当前买家 Facade 薄转发测试：只包装查询结果，不混入写操作或吞掉失败。 */
@ExtendWith(MockitoExtension.class)
class CurrentBuyerFacadeTest {

    /** 写门面不应参与当前身份查询。 */
    @Mock
    private BuyerCmdFacade cmd;

    /** 模拟已完成当前买家查询用例的 Query 门面。 */
    @Mock
    private BuyerQueryFacade query;

    /** 被测门面没有 HTTP 注解，不代表 Controller 已接通；HTTP 闭环另有集成测试。 */
    private BuyerFacadeImpl facade;

    @BeforeEach
    void setUp() {
        facade = new BuyerFacadeImpl(cmd, query);
    }

    /** 统一包装成功结果，只调用一次查询。 */
    @Test
    void wrapsCurrentIdentityWithoutCallingCommands() {
        BuyerResponse identity = new BuyerResponse();
        identity.setAccountId(10L);
        identity.setBuyerId(200L);
        when(query.current()).thenReturn(identity);

        ApiResponse<BuyerResponse> response = facade.current();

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
        BizException failure = new BizException(errorCode);
        when(query.current()).thenThrow(failure);

        assertSame(failure, assertThrows(BizException.class, () -> facade.current()));
        verifyNoInteractions(cmd);
    }

    /** 技术故障同样不能降级为成功。 */
    @Test
    void preservesTechnicalFailure() {
        IllegalStateException failure = new IllegalStateException("测试用查询失败");
        when(query.current()).thenThrow(failure);

        assertSame(failure, assertThrows(IllegalStateException.class, () -> facade.current()));
        verifyNoInteractions(cmd);
    }
}
