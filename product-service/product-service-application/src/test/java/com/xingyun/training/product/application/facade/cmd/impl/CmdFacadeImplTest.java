package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.DomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.UserAbility;
import com.xingyun.training.product.domain.model.product.Product;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CmdFacadeImplTest {
    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void disabledSellerIsRejectedBeforeProductPersistence() {
        // Arrange
        DomainFacade domain = mock(DomainFacade.class);
        UserAbility userAbility = mock(UserAbility.class);
        ProductPublishTransaction transaction = mock(ProductPublishTransaction.class);
        Product product = new Product();
        UserContext.set(new LoginUser(7L, 42L, "SELLER", "seller"));
        doThrow(new BizException(ErrorCode.FORBIDDEN))
                .when(userAbility).verifySellerEnabled(42L);

        // Act
        assertThrows(BizException.class,
                () -> new CmdFacadeImpl(domain, userAbility, transaction).publish(product));

        // Assert
        verify(domain, never()).publish(product);
        verify(transaction, never()).publish(product);
    }
}
