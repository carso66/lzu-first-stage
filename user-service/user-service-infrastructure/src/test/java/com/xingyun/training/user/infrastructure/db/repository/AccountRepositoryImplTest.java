package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import com.xingyun.training.user.infrastructure.db.mapper.AccountMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * <p> @description 单元测试：AccountRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-14
 **/
class AccountRepositoryImplTest {

    private static final long ACCOUNT_ID = 10L;

    private final AccountMapper accountMapper = mock(AccountMapper.class);
    private final AccountRepositoryImpl repository = new AccountRepositoryImpl(accountMapper);

    @Test
    void shouldUpdateOnlyStatusField() {
        // Act
        repository.updateStatus(ACCOUNT_ID, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(accountMapper).updateById(captor.capture());
        AccountPO update = captor.getValue();
        assertEquals(ACCOUNT_ID, update.getId());
        assertEquals(UserStatusEnum.DISABLED.getCode(), update.getStatus());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getAccount());
        assertNull(update.getPasswordHash());
    }

    @Test
    void shouldRejectNullStatusBeforeWriting() {
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> repository.updateStatus(ACCOUNT_ID, null));

        // Assert
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(), exception.getCode());
        verifyNoInteractions(accountMapper);
    }
}
