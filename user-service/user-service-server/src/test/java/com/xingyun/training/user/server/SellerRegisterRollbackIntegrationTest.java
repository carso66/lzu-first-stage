package com.xingyun.training.user.server;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.infrastructure.db.entity.AccountPO;
import com.xingyun.training.user.infrastructure.db.mapper.AccountMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Verifies account insertion rolls back when seller persistence fails. */
@SpringBootTest
class SellerRegisterRollbackIntegrationTest {

    @Autowired
    private SellerCmdFacade sellerCmdFacade;

    @Autowired
    private AccountMapper accountMapper;

    @MockBean
    private SellerDomainFacade sellerDomainFacade;

    @Test
    void shouldRollbackAccountWhenSellerCreationFails() {
        // Arrange
        String accountName = "seller-rollback-" + System.nanoTime();
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(accountName);
        request.setPassword("123456");
        request.setName("回滚卖家");
        request.setPhone("13800000001");
        request.setShopName("回滚店铺");
        when(sellerDomainFacade.create(any())).thenThrow(new IllegalStateException("seller insert failed"));

        // Act
        assertThrows(IllegalStateException.class, () -> sellerCmdFacade.register(request));

        // Assert
        AccountPO account = accountMapper.selectOne(new LambdaQueryWrapper<AccountPO>()
                .eq(AccountPO::getAccount, accountName));
        assertNull(account);
    }
}
