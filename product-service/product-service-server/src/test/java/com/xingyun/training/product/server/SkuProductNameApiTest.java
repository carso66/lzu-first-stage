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
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web 层测试：getSku 返回所属商品的 productName。
 */
@SpringBootTest
@AutoConfigureMockMvc
class SkuProductNameApiTest {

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
    void getSkuShouldReturnProductName() throws Exception {
        Product product = new Product();
        product.setName("iPhone 15");
        product.setCategoryId(10L);
        product.setStatus(ProductStatus.ON);
        product = productRepository.save(product);

        Sku sku = new Sku();
        sku.setProductId(product.getId());
        sku.setSpec("红色-M");
        sku.setPrice(100L);
        sku.setStock(10);
        sku.setStatus(1);
        sku = skuRepository.save(sku);

        String token = tokenService.issue(new LoginUser(100L, 200L, "BUYER", "buyer"));

        mockMvc.perform(get("/internal/skus/" + sku.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.productName").value("iPhone 15"))
                .andExpect(jsonPath("$.data.id").value(sku.getId()))
                .andExpect(jsonPath("$.data.productId").value(product.getId()))
                .andExpect(jsonPath("$.data.spec").value("红色-M"))
                .andExpect(jsonPath("$.data.price").value(100))
                .andExpect(jsonPath("$.data.stock").value(10))
                .andExpect(jsonPath("$.data.status").value(1));
    }

    @Test
    void getSkuShouldReturnUnsellableStatusWhenProductOffShelf() throws Exception {
        Product product = new Product();
        product.setName("下架商品");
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

        mockMvc.perform(get("/internal/skus/" + sku.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value(0));
    }
}
