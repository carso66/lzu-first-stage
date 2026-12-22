package com.xingyun.training.user.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.BaseEntity;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Password;
import com.xingyun.training.user.domain.aggregate.account.valueobject.Phone;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import com.xingyun.training.user.infrastructure.db.mapper.AccountMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AccountRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class AccountRepositoryImplTest {

    private final AccountMapper accountMapper = mock(AccountMapper.class);
    private final AccountRepositoryImpl repository = new AccountRepositoryImpl(accountMapper);

    private AccountPO existingPO() {
        AccountPO po = new AccountPO();
        po.setId(1L);
        po.setAccount("buyer01");
        po.setPasswordHash("hash");
        po.setName("张三");
        po.setPhone("13800000001");
        po.setStatus(UserStatusEnum.ENABLED.getCode());
        po.setRole(UserTypeEnum.BUYER.name());
        po.setCreatedAt(100L);
        po.setUpdatedAt(200L);
        po.setVersion(0);
        return po;
    }

    @Test
    void shouldFindByAccountAndConvertPOToDomain() {
        // Arrange
        when(accountMapper.selectOne(any())).thenReturn(existingPO());

        // Act
        Optional<Account> result = repository.findByAccount("buyer01");

        // Assert
        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
        assertEquals("buyer01", result.get().getAccountInfo().getAccount());
        verify(accountMapper).selectOne(any());
    }

    @Test
    void shouldReturnEmptyWhenFindByAccountFindsNothing() {
        // Arrange
        when(accountMapper.selectOne(any())).thenReturn(null);

        // Act
        Optional<Account> result = repository.findByAccount("nobody");

        // Assert
        assertTrue(result.isEmpty());
        verify(accountMapper).selectOne(any());
    }

    @Test
    void shouldFindByIdAndConvertPOToDomain() {
        // Arrange
        when(accountMapper.selectById(1L)).thenReturn(existingPO());

        // Act
        Optional<Account> result = repository.findById(1L);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
        assertEquals("buyer01", result.get().getAccountInfo().getAccount());
        verify(accountMapper).selectById(1L);
    }

    @Test
    void shouldReturnEmptyWhenFindByIdFindsNothing() {
        // Arrange
        when(accountMapper.selectById(1L)).thenReturn(null);

        // Act
        Optional<Account> result = repository.findById(1L);

        // Assert
        assertTrue(result.isEmpty());
        verify(accountMapper).selectById(1L);
    }

    @Test
    void shouldReturnEmptyListWithoutQueryWhenFindByIdsIsNullOrEmpty() {
        // Arrange
        List<Long> nullIds = null;
        List<Long> emptyIds = List.of();

        // Act
        List<Account> nullResult = repository.findByIds(nullIds);
        List<Account> emptyResult = repository.findByIds(emptyIds);

        // Assert
        assertTrue(nullResult.isEmpty());
        assertTrue(emptyResult.isEmpty());
        verifyNoInteractions(accountMapper);
    }

    @Test
    void shouldFindByIdsAndConvertAllPOs() {
        // Arrange
        AccountPO second = existingPO();
        second.setId(2L);
        second.setAccount("seller01");
        when(accountMapper.selectBatchIds(List.of(1L, 2L))).thenReturn(List.of(existingPO(), second));

        // Act
        List<Account> result = repository.findByIds(List.of(1L, 2L));

        // Assert
        assertEquals(2, result.size());
        assertEquals("buyer01", result.get(0).getAccountInfo().getAccount());
        assertEquals("seller01", result.get(1).getAccountInfo().getAccount());
        verify(accountMapper).selectBatchIds(List.of(1L, 2L));
    }

    @Test
    void shouldPageAndConvertRecordsWithMetadata() {
        // Arrange
        Page<AccountPO> mapperPage = new Page<>(1, 10);
        mapperPage.setRecords(List.of(existingPO()));
        mapperPage.setTotal(1L);
        when(accountMapper.selectPage(ArgumentMatchers.<Page<AccountPO>>any(),
                ArgumentMatchers.<Wrapper<AccountPO>>any())).thenReturn(mapperPage);

        // Act
        PageResult<Account> result = repository.page(1, 10, "buyer", 1);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("buyer01", result.getList().get(0).getAccountInfo().getAccount());
        verify(accountMapper).selectPage(ArgumentMatchers.<Page<AccountPO>>any(),
                ArgumentMatchers.<Wrapper<AccountPO>>any());
    }

    @Test
    void shouldSaveAccountAndBackfillIdAndAuditFields() {
        // Arrange
        when(accountMapper.insert(any(AccountPO.class))).thenAnswer(invocation -> {
            AccountPO po = invocation.getArgument(0);
            po.setId(10L);
            return 1;
        });
        Account account = new Account();
        account.getAccountInfo().setAccount("buyer01");
        account.getAccountInfo().setName("张三");
        account.getAccountInfo().setPhone(Phone.of("13800000001"));
        account.getAccountInfo().setPassword(Password.of("hash"));
        account.getAccountInfo().setStatus(UserStatusEnum.ENABLED);
        account.getAccountInfo().setRole(UserTypeEnum.BUYER);

        // Act
        Account saved = repository.save(account);

        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(accountMapper).insert(captor.capture());
        AccountPO po = captor.getValue();
        assertEquals(10L, po.getId());
        assertEquals("buyer01", po.getAccount());
        assertEquals("hash", po.getPasswordHash());
        assertEquals("张三", po.getName());
        assertEquals("13800000001", po.getPhone());
        assertEquals(1, po.getStatus());
        assertEquals("BUYER", po.getRole());
        assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
        assertNotNull(po.getCreatedAt());
        assertNotNull(po.getUpdatedAt());

        assertEquals(10L, saved.getId());
        assertEquals(10L, saved.getAccountInfo().getAccountId());
        assertEquals(po.getCreatedAt(), saved.getCreatedAt());
        assertEquals(po.getUpdatedAt(), saved.getUpdatedAt());
        assertEquals(po.getVersion(), saved.getVersion());
    }

    @Test
    void shouldRejectSaveWhenAccountAlreadyHasId() {
        // Arrange
        Account account = new Account();
        account.setId(1L);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(account));

        // Assert
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(accountMapper);
    }

    @Test
    void shouldUpdateOnlyChangedFieldsThroughConsumer() {
        // Arrange
        when(accountMapper.selectById(1L)).thenReturn(existingPO());

        // Act
        repository.update(1L, account -> {
            account.getAccountInfo().setAccount("buyer02");
            account.getAccountInfo().setPassword(Password.of("new-hash"));
            account.getAccountInfo().setName("新名称");
            account.getAccountInfo().setPhone(Phone.of("13900000002"));
            account.getAccountInfo().setStatus(UserStatusEnum.DISABLED);
            account.getAccountInfo().setRole(UserTypeEnum.SELLER);
        });

        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(accountMapper).updateById(captor.capture());
        AccountPO po = captor.getValue();
        assertEquals(1L, po.getId());
        assertEquals("buyer02", po.getAccount());
        assertEquals("new-hash", po.getPasswordHash());
        assertEquals("新名称", po.getName());
        assertEquals("13900000002", po.getPhone());
        assertEquals(0, po.getStatus());
        assertEquals("SELLER", po.getRole());
        assertNotNull(po.getUpdatedAt());
        assertNull(po.getCreatedAt());
        assertNull(po.getVersion());
    }

    @Test
    void shouldSkipUpdateByIdWhenConsumerChangesNothing() {
        // Arrange
        when(accountMapper.selectById(1L)).thenReturn(existingPO());

        // Act
        repository.update(1L, account -> {
        });

        // Assert
        verify(accountMapper).selectById(1L);
        verify(accountMapper, never()).updateById(any(AccountPO.class));
    }

    @Test
    void shouldThrowWhenUpdateTargetDoesNotExist() {
        // Arrange
        when(accountMapper.selectById(1L)).thenReturn(null);

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> repository.update(1L, account -> account.getAccountInfo().setName("新名称")));

        // Assert
        assertEquals(UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(accountMapper, never()).updateById(any(AccountPO.class));
    }

    @Test
    void shouldUpdateOnlyStatusFields() {
        // Arrange & Act
        repository.updateStatus(1L, UserStatusEnum.DISABLED);

        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(accountMapper).updateById(captor.capture());
        AccountPO po = captor.getValue();
        assertEquals(1L, po.getId());
        assertEquals(0, po.getStatus());
        assertNotNull(po.getUpdatedAt());
        assertNull(po.getAccount());
        assertNull(po.getPasswordHash());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getRole());
        assertNull(po.getCreatedAt());
        assertNull(po.getVersion());
    }

    @Test
    void shouldUpdateOnlyPasswordFields() {
        // Arrange & Act
        repository.updatePassword(1L, "new-hash");

        // Assert
        ArgumentCaptor<AccountPO> captor = ArgumentCaptor.forClass(AccountPO.class);
        verify(accountMapper).updateById(captor.capture());
        AccountPO po = captor.getValue();
        assertEquals(1L, po.getId());
        assertEquals("new-hash", po.getPasswordHash());
        assertNotNull(po.getUpdatedAt());
        assertNull(po.getAccount());
        assertNull(po.getName());
        assertNull(po.getPhone());
        assertNull(po.getStatus());
        assertNull(po.getRole());
        assertNull(po.getCreatedAt());
        assertNull(po.getVersion());
    }

    @Test
    void shouldReturnTrueWhenAccountExists() {
        // Arrange
        when(accountMapper.selectCount(any())).thenReturn(1L);

        // Act
        boolean exists = repository.existsByAccount("buyer01");

        // Assert
        assertTrue(exists);
        verify(accountMapper).selectCount(any());
    }

    @Test
    void shouldReturnFalseWhenAccountDoesNotExist() {
        // Arrange
        when(accountMapper.selectCount(any())).thenReturn(0L);

        // Act
        boolean exists = repository.existsByAccount("nobody");

        // Assert
        assertFalse(exists);
        verify(accountMapper).selectCount(any());
    }
}
