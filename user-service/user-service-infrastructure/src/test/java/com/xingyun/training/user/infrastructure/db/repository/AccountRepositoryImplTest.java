package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import com.xingyun.training.user.infrastructure.db.mapper.AccountMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 账号资料更新仅写变化字段，保留登录账号、密码、角色及状态。
 *
 * @author 训练项目组
 * @date 2026-12-14
 */
class AccountRepositoryImplTest {
    private final AccountMapper mapper = mock(AccountMapper.class);
    private final AccountRepositoryImpl repository = new AccountRepositoryImpl(mapper);

    private AccountPO existingAccount() {
        AccountPO po = new AccountPO();
        po.setId(10L);
        po.setAccount("buyer01");
        po.setPasswordHash("old-hash");
        po.setName("原姓名");
        po.setPhone("13800000001");
        po.setRole("BUYER");
        po.setStatus(1);
        po.setCreatedAt(100L);
        po.setUpdatedAt(200L);
        po.setVersion(0);
        return po;
    }

    @Test
    void profileUpdateDoesNotOverwriteLoginFields() {
        // Arrange
        when(mapper.selectById(10L)).thenReturn(existingAccount());
        // Act
        repository.update(10L, account -> {
            account.getAccountInfo().setName("新姓名");
            account.getAccountInfo().setPhone(Phone.of("13900000001"));
        });
        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(mapper).updateById(captor.capture());
        AccountPO update = captor.getValue();
        assertEquals(10L, update.getId());
        assertEquals("新姓名", update.getName());
        assertEquals("13900000001", update.getPhone());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getAccount());
        assertNull(update.getPasswordHash());
        assertNull(update.getRole());
        assertNull(update.getStatus());
        assertNull(update.getCreatedAt());
        assertNull(update.getVersion());
    }

    @Test
    void unchangedProfileDoesNotIssueUpdate() {
        // Arrange
        when(mapper.selectById(10L)).thenReturn(existingAccount());
        // Act
        repository.update(10L, account -> account.getAccountInfo().setName("原姓名"));
        // Assert
        verify(mapper, never()).updateById(any(AccountPO.class));
    }
}
