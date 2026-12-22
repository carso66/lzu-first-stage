package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.application.facade.domain.SellerDomainFacade;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.seller.root.Seller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * <p> @description 集成测试：SellerRegisterRollbackIntegrationTest，验证卖家创建失败时账号插入随事务一起回滚，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerRegisterRollbackIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @MockBean
    private SellerDomainFacade sellerDomainFacade;

    @Test
    void shouldRollbackAccountWhenSellerCreationFails() throws Exception {
        // Arrange - 让卖家保存抛异常，模拟账号落库后第二步失败
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "rollbackSeller" + nano;
        when(sellerDomainFacade.create(any(Seller.class)))
                .thenThrow(new IllegalStateException("seller insert failed"));

        // Act
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "回滚卖家", "phone", "133" + suffix, "shopName", "回滚店铺"),
                String.class);

        // Assert - 接口返回 500，且账号已被事务回滚，未残留半成品数据
        assertEquals(500, response.getStatusCode().value());
        assertEquals(UserServiceErrorCode.INTERNAL_ERROR.getCode(),
                objectMapper.readTree(response.getBody()).path("code").asInt());
        assertTrue(accountRepository.findByAccount(account).isEmpty());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
