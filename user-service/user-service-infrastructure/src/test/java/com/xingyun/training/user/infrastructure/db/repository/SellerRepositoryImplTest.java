package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 仓储单测关注生成 ID 回填和局部更新；分页 SQL 在 HTTP 集成测试中验证。 */
class SellerRepositoryImplTest {
    private final SellerMapper mapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(mapper);

    private SellerPO existing() {
        SellerPO po = new SellerPO();
        po.setId(1L);
        po.setAccountId(10L);
        po.setName("原姓名");
        po.setPhone("13800000001");
        po.setShopName("原店铺");
        po.setStatus(1);
        po.setCreatedAt(100L);
        po.setUpdatedAt(200L);
        po.setVersion(0);
        return po;
    }

    @Test
    void findByIdMapsExistingRecordAndReturnsEmptyForMissingRecord() {
        when(mapper.selectById(1L)).thenReturn(existing());
        assertEquals("原店铺", repository.findById(1L).orElseThrow().getSellerInfo().getShopName());
        assertTrue(repository.findById(99L).isEmpty());
    }

    @Test
    void findByAccountIdMapsRecordAndHandlesMissingRecord() {
        when(mapper.selectOne(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(existing()).thenReturn(null);
        assertEquals(10L, repository.findByAccountId(10L).orElseThrow().getAccountInfo().getAccountId());
        assertTrue(repository.findByAccountId(99L).isEmpty());
    }

    @Test
    void saveFillsGeneratedIdAndTimestamps() {
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(10L);
        seller.getSellerInfo().setShopName("新店铺");
        when(mapper.insert(any(SellerPO.class))).thenAnswer(call -> {
            SellerPO po = call.getArgument(0);
            po.setId(9L);
            return 1;
        });
        Seller saved = repository.save(seller);
        assertSame(seller, saved);
        assertEquals(9L, saved.getId());
        assertEquals(9L, saved.getSellerInfo().getSellerId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
    }

    @Test
    void saveRejectsNullOrAlreadyPersistedSeller() {
        Seller seller = new Seller();
        seller.setId(1L);
        for (Seller invalid : java.util.Arrays.asList(null, seller)) {
            BizException exception = assertThrows(BizException.class, () -> repository.save(invalid));
            assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        }
        verifyNoInteractions(mapper);
    }

    @Test
    void updateWritesOnlyChangedShopName() {
        when(mapper.selectById(1L)).thenReturn(existing());
        repository.update(1L, seller -> seller.getSellerInfo().setShopName("新店铺"));
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(mapper).updateById(captor.capture());
        SellerPO update = captor.getValue();
        assertEquals(1L, update.getId());
        assertEquals("新店铺", update.getShopName());
        assertNotNull(update.getUpdatedAt());
        assertNull(update.getName());
        assertNull(update.getPhone());
        assertNull(update.getStatus());
        assertNull(update.getAccountId());
        assertNull(update.getCreatedAt());
        assertNull(update.getVersion());
    }

    @Test
    void updateCanChangeAllProfileFieldsAndStatus() {
        when(mapper.selectById(1L)).thenReturn(existing());
        repository.update(1L, seller -> {
            seller.getSellerInfo().setName("新姓名");
            seller.getSellerInfo().setPhone("13900000001");
            seller.getSellerInfo().setShopName("新店铺");
            seller.getSellerInfo().setStatus(UserStatusEnum.DISABLED);
        });
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(mapper).updateById(captor.capture());
        assertEquals("新姓名", captor.getValue().getName());
        assertEquals("13900000001", captor.getValue().getPhone());
        assertEquals("新店铺", captor.getValue().getShopName());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    void unchangedProfileDoesNotIssueUpdate() {
        when(mapper.selectById(1L)).thenReturn(existing());
        repository.update(1L, seller -> seller.getSellerInfo().setShopName("原店铺"));
        verify(mapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void missingSellerCannotBeUpdated() {
        BizException exception = assertThrows(BizException.class,
                () -> repository.update(99L, seller -> seller.getSellerInfo().setName("新姓名")));
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(), exception.getCode());
        verify(mapper, never()).updateById(any(SellerPO.class));
    }

    @Test
    void updateStatusDoesNotOverwriteProfile() {
        repository.updateStatus(1L, UserStatusEnum.DISABLED);
        ArgumentCaptor<SellerPO> captor = ArgumentCaptor.forClass(SellerPO.class);
        verify(mapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getStatus());
        assertNull(captor.getValue().getName());
        assertNull(captor.getValue().getPhone());
        assertNull(captor.getValue().getShopName());
    }
}
