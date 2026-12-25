package com.xingyun.training.product.server;

import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web 层测试：回补库存接口的 HTTP 状态码与响应。
 */
@SpringBootTest
@AutoConfigureMockMvc
class SkuRestoreApiTest {

    @MockBean
    private UserProxy userProxy;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SkuRepository skuRepository;

    @Test
    void restoreWithMissingRecordShouldReturn404() throws Exception {
        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(post("/internal/skus/1/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"deductRequestId\":\"MISSING-" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(4203))
                .andExpect(jsonPath("$.message").value("扣减记录不存在"));
    }

    @Test
    void restoreWithRequestIdShouldReturn403ForSeller() throws Exception {
        String token = tokenService.issue(new LoginUser(300L, 300L, "SELLER", "seller"));

        mockMvc.perform(post("/internal/skus/1/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"deductRequestId\":\"MISSING-" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void restoreWithWrongOwnerShouldReturn403() throws Exception {
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(1L, requestId, 1, 999L);
        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(post("/internal/skus/1/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"deductRequestId\":\"" + requestId + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void restoreWithoutRequestIdShouldReturn403ForBuyer() throws Exception {
        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(post("/internal/skus/1/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void restoreWithRequestIdShouldReturnTrue() throws Exception {
        Sku sku = createSku(10);
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(sku.getId(), requestId, 1, 200L);
        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(post("/internal/skus/" + sku.getId() + "/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"deductRequestId\":\"" + requestId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(true));

        assertEquals(11, skuRepository.findById(sku.getId()).orElseThrow().getStock());
    }

    @Test
    void restoreWithoutRequestIdShouldReturnTrueForSeller() throws Exception {
        Sku sku = createSku(10);
        String token = tokenService.issue(new LoginUser(300L, 300L, "SELLER", "seller"));

        mockMvc.perform(post("/internal/skus/" + sku.getId() + "/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(true));

        assertEquals(12, skuRepository.findById(sku.getId()).orElseThrow().getStock());
    }

    @Test
    void restoreWithZeroQuantityShouldReturn400() throws Exception {
        String token = tokenService.issue(new LoginUser(300L, 300L, "SELLER", "seller"));

        mockMvc.perform(post("/internal/skus/1/restore")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    private Sku createSku(int stock) {
        Sku sku = new Sku();
        sku.setProductId(9001L);
        sku.setSpec("restore-api-" + UUID.randomUUID());
        sku.setPrice(100L);
        sku.setStock(stock);
        sku.setStatus(1);
        return skuRepository.save(sku);
    }

    private void createRecord(Long skuId, String requestId, int quantity, Long buyerId) {
        SkuDeductRecord record = new SkuDeductRecord();
        record.setDeductRequestId(requestId);
        record.setSkuId(skuId);
        record.setQuantity(quantity);
        record.setBuyerId(buyerId);
        record.setAccountId(100L);
        record.setStatus(SkuDeductRecord.STATUS_DEDUCTED);
        skuRepository.saveDeductRecord(record);
    }
}