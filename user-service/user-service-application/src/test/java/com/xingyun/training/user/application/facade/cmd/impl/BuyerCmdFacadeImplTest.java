package com.xingyun.training.user.application.facade.cmd.impl;

import com.xingyun.training.user.application.ability.PasswordAbilityProvider;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import org.junit.jupiter.api.Test;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 买家修改的编排测试：使用关联账号 ID 同步资料，省略字段保留原值。
 *
 * @author 训练项目组
 * @date 2026-12-14
 */
class BuyerCmdFacadeImplTest {
    private final AccountDomainFacade accounts = mock(AccountDomainFacade.class);
    private final BuyerDomainFacade buyers = mock(BuyerDomainFacade.class);
    private final PasswordAbilityProvider passwords = mock(PasswordAbilityProvider.class);
    private final BuyerCmdFacadeImpl facade = new BuyerCmdFacadeImpl(accounts, buyers, passwords);

    @Test
    void updateSynchronizesProvidedFieldsWithAssociatedAccount() {
        // Arrange
        Buyer buyer = new Buyer();
        buyer.setId(20L);
        buyer.getAccountInfo().setAccountId(10L);
        buyer.getBuyerInfo().setName("原姓名");
        buyer.getBuyerInfo().setPhone("13800000001");
        when(buyers.getById(20L)).thenReturn(buyer);
        doAnswer(call -> {
            Consumer<Buyer> change = call.getArgument(1);
            change.accept(buyer);
            return null;
        }).when(buyers).update(eq(20L), any());
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        request.setName("新姓名");
        // Act
        BuyerResponse response = facade.update(20L, request);
        // Assert
        assertEquals("新姓名", response.getName());
        assertEquals("138****0001", response.getPhone());
        verify(accounts).updateProfile(10L, "新姓名", null);
        verify(buyers, times(2)).getById(20L);
    }

    @Test
    void missingBuyerDoesNotUpdateAccount() {
        // Arrange
        when(buyers.getById(20L)).thenThrow(new BizException(UserServiceErrorCode.BUYER_NOT_FOUND));
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> facade.update(20L, new UpdateBuyerRequest()));
        // Assert
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(accounts);
    }
}
