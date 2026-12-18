package com.xingyun.training.user.server;

import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class SellerRegisterIntegrationTest {

    @Autowired
    private SellerCmdFacade sellerCmdFacade;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @SpyBean
    private SellerDomainFacade sellerDomainFacade;

    @Test
    void shouldPersistSellerAndSellerRoleAccountTogether() {
        // Arrange
        RegisterSellerRequest request = request("seller-success");

        // Act
        SellerResponse response = sellerCmdFacade.register(request);

        // Assert
        Integer accountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account WHERE account = ?", Integer.class, request.getAccount());
        Integer sellerCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM seller WHERE account_id = ?", Integer.class, response.getAccountId());
        String role = jdbcTemplate.queryForObject(
                "SELECT role FROM account WHERE account = ?", String.class, request.getAccount());
        assertEquals(1, accountCount);
        assertEquals(1, sellerCount);
        assertEquals(UserTypeEnum.SELLER.name(), role);
    }

    @Test
    void shouldRollbackAccountWhenSellerPersistenceFails() {
        // Arrange
        RegisterSellerRequest request = request("seller-rollback");
        doThrow(new IllegalStateException("simulated seller persistence failure"))
                .when(sellerDomainFacade).create(any(Seller.class));

        // Act
        assertThrows(IllegalStateException.class, () -> sellerCmdFacade.register(request));

        // Assert
        Integer accountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account WHERE account = ?", Integer.class, request.getAccount());
        Integer sellerCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM seller WHERE phone = ?", Integer.class, request.getPhone());
        assertEquals(0, accountCount);
        assertEquals(0, sellerCount);
    }

    @Test
    void shouldRejectDuplicatePhoneWithoutCreatingSecondAccount() {
        // Arrange
        RegisterSellerRequest original = request("seller-phone-original");
        RegisterSellerRequest duplicate = request("seller-phone-duplicate");
        duplicate.setPhone(original.getPhone());
        sellerCmdFacade.register(original);

        // Act
        assertThrows(DuplicateKeyException.class, () -> sellerCmdFacade.register(duplicate));

        // Assert
        Integer duplicateAccountCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account WHERE account = ?", Integer.class, duplicate.getAccount());
        assertEquals(0, duplicateAccountCount);
    }

    private RegisterSellerRequest request(String account) {
        RegisterSellerRequest request = new RegisterSellerRequest();
        request.setAccount(account);
        request.setPassword("secret123");
        request.setName("Test Seller");
        request.setPhone("138" + String.format("%08d", Math.abs(account.hashCode() % 100_000_000)));
        request.setShopName("Test Shop");
        return request;
    }
}
