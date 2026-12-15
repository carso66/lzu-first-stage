package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：卖家启用状态判定。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserAbilityImplTest {

    private final UserProxy userProxy = mock(UserProxy.class);
    private final UserAbilityImpl userAbility = new UserAbilityImpl(userProxy);

    @Test
    void returnsSellerWhenEnabled() {
        // Arrange
        when(userProxy.querySeller(7L)).thenReturn(seller(1));

        // Act
        SellerInfo seller = userAbility.verifySellerEnabled(7L);

        // Assert
        assertEquals(7L, seller.getSellerId());
        verify(userProxy).querySeller(7L);
    }

    @Test
    void rejectsWhenSellerDisabled() {
        // Arrange
        when(userProxy.querySeller(7L)).thenReturn(seller(0));

        // Act
        BizException exception = assertThrows(BizException.class, () -> userAbility.verifySellerEnabled(7L));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), exception.getCode());
    }

    @Test
    void rejectsWhenStatusMissing() {
        // Arrange
        when(userProxy.querySeller(7L)).thenReturn(seller(null));

        // Act
        BizException exception = assertThrows(BizException.class, () -> userAbility.verifySellerEnabled(7L));

        // Assert
        assertEquals(ProductServiceErrorCode.SELLER_UNAVAILABLE.getCode(), exception.getCode());
    }

    private SellerInfo seller(Integer status) {
        SellerInfo seller = new SellerInfo();
        seller.setSellerId(7L);
        seller.setAccountId(70L);
        seller.setStatus(status);
        return seller;
    }
}
