package com.xingyun.training.user.infrastructure.db.repository;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证卖家主键回填和字段差异更新。 */
class SellerRepositoryImplTest {

    private final SellerMapper mapper = mock(SellerMapper.class);
    private final SellerRepositoryImpl repository = new SellerRepositoryImpl(mapper);

    @Test
    void backfillsGeneratedSellerIdOnInsert() {
        Seller seller = new Seller();
        seller.getAccountInfo().setAccountId(4L);
        seller.getSellerInfo().setStatus(UserStatusEnum.ENABLED);
        when(mapper.insert(isA(SellerPO.class))).thenAnswer(call -> {
            SellerPO inserted = call.getArgument(0);
            assertEquals(4L, inserted.getAccountId());
            inserted.setId(7L);
            return 1;
        });

        var result = repository.save(seller);

        assertEquals(7L, result.getId());
        assertEquals(7L, result.getSellerInfo().getSellerId());
    }

    @Test
    void updatesOnlyTheRequestedField() {
        SellerPO stored = storedSeller();
        when(mapper.selectById(7L)).thenReturn(stored);

        repository.update(7L, seller -> seller.getSellerInfo().setShopName("new-shop"));

        var update = ArgumentCaptor.forClass(SellerPO.class);
        verify(mapper).updateById(update.capture());
        assertEquals("new-shop", update.getValue().getShopName());
        assertNull(update.getValue().getName());
        assertNull(update.getValue().getPhone());
        assertNull(update.getValue().getStatus());
        assertNull(update.getValue().getAccountId());
    }

    @Test
    void unchangedProfileSkipsSqlUpdate() {
        when(mapper.selectById(7L)).thenReturn(storedSeller());

        repository.update(7L, seller -> seller.getSellerInfo().setShopName("old-shop"));

        verify(mapper, never()).updateById(isA(SellerPO.class));
    }

    private SellerPO storedSeller() {
        SellerPO stored = new SellerPO();
        stored.setId(7L);
        stored.setAccountId(4L);
        stored.setName("name");
        stored.setPhone("13800000001");
        stored.setShopName("old-shop");
        stored.setStatus(1);
        return stored;
    }
}
