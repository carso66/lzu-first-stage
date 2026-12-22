package com.xingyun.training.user.server;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.common.util.MaskUtil;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.infrastructure.db.entity.SellerPO;
import com.xingyun.training.user.infrastructure.db.mapper.SellerMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 集成测试：SellerRegisterIntegrationTest，验证卖家注册落库、BCrypt 密码、登录与账号详情查询，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerRegisterIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SellerMapper sellerMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void registerLoginAndVerifySellerPersistence() throws Exception {
        // Arrange
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "seller" + nano;
        String phone = "139" + suffix;
        String shopName = "兰州优选旗舰店";
        String expectedMaskedPhone = MaskUtil.maskPhone(phone);
        Map<String, Object> register = Map.of(
                "account", account,
                "password", "123456",
                "name", "李四",
                "phone", phone,
                "shopName", shopName
        );

        // Act - 1: 注册卖家并获取 sellerId / accountId
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/sellers/register"), register, String.class);

        // Assert - 1: 接口返回的数据与脱敏字段
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long sellerId = registerBody.path("data").path("sellerId").asLong();
        long accountId = registerBody.path("data").path("accountId").asLong();
        assertTrue(sellerId > 0);
        assertTrue(accountId > 0);
        assertEquals("李四", registerBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, registerBody.path("data").path("phone").asText());
        assertEquals(shopName, registerBody.path("data").path("shopName").asText());
        assertEquals(1, registerBody.path("data").path("status").asInt());

        // Assert - 2: seller 与 account 均已落库，账号角色为 SELLER 且密码已加密
        SellerPO sellerPO = sellerMapper.selectOne(new LambdaQueryWrapper<SellerPO>()
                .eq(SellerPO::getAccountId, accountId));
        assertNotNull(sellerPO);
        assertEquals(sellerId, sellerPO.getId());
        assertEquals(accountId, sellerPO.getAccountId());
        assertEquals("李四", sellerPO.getName());
        assertEquals(phone, sellerPO.getPhone());
        assertEquals(shopName, sellerPO.getShopName());
        assertEquals(1, sellerPO.getStatus());

        Account savedAccount = accountRepository.findByAccount(account).orElseThrow();
        assertEquals(UserTypeEnum.SELLER, savedAccount.getAccountInfo().getRole());
        assertEquals("李四", savedAccount.getAccountInfo().getName());
        String passwordHash = savedAccount.getAccountInfo().getPassword().getHash();
        assertFalse("123456".equals(passwordHash));
        assertTrue(passwordHash.startsWith("$2"));

        // Act - 2: 登录并查询账号详情
        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"),
                String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        JsonNode loginBody = objectMapper.readTree(loginResponse.getBody());
        assertEquals(0, loginBody.path("code").asInt());
        assertEquals("SELLER", loginBody.path("data").path("role").asText());
        assertEquals(accountId, loginBody.path("data").path("accountId").asLong());
        String token = loginBody.path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> authEntity = new HttpEntity<>(headers);
        ResponseEntity<String> accountDetailResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId), HttpMethod.GET, authEntity, String.class);

        // Assert - 3: 账号详情体现 SELLER 角色与脱敏手机号
        assertEquals(200, accountDetailResponse.getStatusCode().value());
        JsonNode accountDetailBody = objectMapper.readTree(accountDetailResponse.getBody());
        assertEquals(0, accountDetailBody.path("code").asInt());
        assertEquals(accountId, accountDetailBody.path("data").path("accountId").asLong());
        assertEquals(account, accountDetailBody.path("data").path("account").asText());
        assertEquals("李四", accountDetailBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, accountDetailBody.path("data").path("phone").asText());
        assertEquals("SELLER", accountDetailBody.path("data").path("role").asText());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
