package com.xingyun.training.product.server.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** 商品仓储集成测试，验证属性持久化、分页筛选和上下架。 */
@SpringBootTest
@Transactional
class ProductRepositoryImplTest {

    @Autowired
    private ProductRepository repository;

    private Product newProduct(Long categoryId, String name, ProductStatus status) {
        Product product = new Product();
        product.setName(name);
        product.setCategoryId(categoryId);
        product.setStatus(status);
        product.setAttributes(Map.of("面料", "纯棉", "颜色", "蓝色"));
        return product;
    }

    @Test
    void shouldSaveAndReadBackAttributes() {
        Product product = newProduct(3L, "纯棉短袖", ProductStatus.DRAFT);

        Product saved = repository.save(product);

        assertNotNull(product.getId());
        assertEquals(product.getId(), saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        Product actual = repository.findById(saved.getId()).orElseThrow();
        assertEquals(product, actual);
        assertEquals("纯棉", actual.getAttributes().get("面料"));
        assertTrue(repository.findById(-1L).isEmpty());
    }

    @Test
    void shouldRejectNullAndExistingIdOnInsert() {
        Product product = newProduct(3L, "短袖", ProductStatus.DRAFT);
        product.setId(10L);

        BizException missing = assertThrows(BizException.class, () -> repository.save(null));
        BizException withId = assertThrows(BizException.class, () -> repository.save(product));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missing.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), withId.getCode());
    }

    @Test
    void shouldCombineKeywordStatusAndCategory() {
        Product match = repository.save(newProduct(3L, "蓝色短袖上衣", ProductStatus.ON));
        // 每条干扰数据只改变一个条件，能发现漏写的筛选项。
        repository.save(newProduct(3L, "蓝色长袖上衣", ProductStatus.ON));
        repository.save(newProduct(3L, "蓝色短袖上衣", ProductStatus.OFF));
        repository.save(newProduct(4L, "蓝色短袖上衣", ProductStatus.ON));

        PageResult<Product> result = repository.page(1, 10, "短袖", ProductStatus.ON, 3L);

        assertEquals(1L, result.getTotal());
        assertEquals(List.of(match), result.getList());
    }

    @Test
    void shouldKeepTotalAcrossPagesAndIgnoreBlankKeyword() {
        Product oldest = repository.save(newProduct(3L, "短袖", ProductStatus.DRAFT));
        Product middle = repository.save(newProduct(4L, "长袖", ProductStatus.ON));
        Product newest = repository.save(newProduct(3L, "外套", ProductStatus.OFF));

        PageResult<Product> first = repository.page(1, 2, null, null, null);
        PageResult<Product> second = repository.page(2, 2, "   ", null, null);

        assertEquals(List.of(newest, middle), first.getList());
        assertEquals(List.of(oldest), second.getList());
        assertEquals(3L, first.getTotal());
        assertEquals(3L, second.getTotal());
        assertEquals(2, second.getPage());
        assertEquals(2, second.getSize());
    }

    @Test
    void shouldReturnEmptyPageWhenNothingMatches() {
        repository.save(newProduct(3L, "短袖", ProductStatus.ON));

        PageResult<Product> result = repository.page(1, 10, "长裤", null, null);

        assertTrue(result.getList().isEmpty());
        assertEquals(0L, result.getTotal());
    }

    @Test
    void shouldChangeStatusWithoutOverwritingOtherFields() {
        Product saved = repository.save(newProduct(3L, "短袖", ProductStatus.DRAFT));

        repository.updateStatus(saved.getId(), ProductStatus.ON);
        Product online = repository.findById(saved.getId()).orElseThrow();
        assertEquals(ProductStatus.ON, online.getStatus());

        repository.updateStatus(saved.getId(), ProductStatus.OFF);
        Product offline = repository.findById(saved.getId()).orElseThrow();
        assertEquals(ProductStatus.OFF, offline.getStatus());
        assertEquals(saved.getName(), offline.getName());
        assertEquals(saved.getCategoryId(), offline.getCategoryId());
        assertEquals(saved.getAttributes(), offline.getAttributes());
        assertEquals(saved.getCreatedAt(), offline.getCreatedAt());
    }

    @Test
    void shouldRejectNullStatus() {
        Product saved = repository.save(newProduct(3L, "短袖", ProductStatus.ON));

        BizException error = assertThrows(BizException.class,
                () -> repository.updateStatus(saved.getId(), null));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertEquals(saved, repository.findById(saved.getId()).orElseThrow());
    }
}
