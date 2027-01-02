package com.xingyun.training.product.server;

import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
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
 * Web 层测试：扣减库存接口的可售状态校验（下架/草稿商品不可扣减）。
 */
@SpringBootTest
@AutoConfigureMockMvc
class SkuDeductApiTest {

    @MockBean
    private UserProxy userProxy;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SkuRepository skuRepository;

    @Test
    void deductShouldReturn404WhenProductOffShelf() throws Exception {
        Product product = new Product();
        product.setName("已下架商品");
        product.setCategoryId(10L);
        product.setStatus(ProductStatus.OFF);
        product = productRepository.save(product);

        Sku sku = new Sku();
        sku.setProductId(product.getId());
        sku.setSpec("标准版");
        sku.setPrice(100L);
        sku.setStock(10);
        sku.setStatus(1);
        sku = skuRepository.save(sku);

        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(post("/internal/skus/" + sku.getId() + "/deduct")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"deductRequestId\":\"REQ-" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(4201))
                .andExpect(jsonPath("$.message").value("SKU 不存在"));

        assertEquals(10, skuRepository.findById(sku.getId()).orElseThrow().getStock());
    }
}
