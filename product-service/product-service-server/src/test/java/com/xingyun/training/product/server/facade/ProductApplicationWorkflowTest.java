package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

/** 只模拟远程卖家校验，六个应用门面、事务、仓储和 H2 均使用真实实现。 */
@SpringBootTest
@Transactional
class ProductApplicationWorkflowTest {
    @MockBean private UserAbility users;
    @Autowired private CategoryCmdFacade categoryCmd;
    @Autowired private CategoryQueryFacade categoryQuery;
    @Autowired private AttributeTemplateCmdFacade attributeCmd;
    @Autowired private AttributeTemplateQueryFacade attributeQuery;
    @Autowired private ProductCmdFacade productCmd;
    @Autowired private ProductQueryFacade productQuery;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void login() {
        UserContext.set(new LoginUser(10L, 3L, "SELLER", "卖家甲"));
    }

    @AfterEach
    void clearLogin() {
        UserContext.clear();
    }

    private Long category(Long parent, String name, int sort) {
        var request = new CategoryCreateRequest();
        request.setParentId(parent);
        request.setName(name);
        request.setSort(sort);
        return categoryCmd.createCategory(request).getId();
    }

    private void template(Long categoryId, String name, boolean required, String... options) {
        var request = new AttributeTemplateCreateRequest();
        request.setCategoryId(categoryId);
        request.setName(name);
        request.setOptions(List.of(options));
        request.setRequired(required);
        request.setSkuDimension(required);
        attributeCmd.createAttributeTemplate(request);
    }

    private SkuRequest sku(String spec, int stock) {
        var request = new SkuRequest();
        request.setSpec(spec);
        request.setPrice(9900L);
        request.setStock(stock);
        return request;
    }

    private ProductCreateRequest shirt(Long categoryId) {
        var request = new ProductCreateRequest();
        request.setCategoryId(categoryId);
        request.setName("纯棉短袖 T恤");
        request.setAttributes(Map.of("颜色", "红色、蓝色", "尺码", "M、L"));
        request.setSkus(List.of(sku("红色-M", 1), sku("蓝色-L", 10)));
        return request;
    }

    private StockDeductRequest one() {
        var request = new StockDeductRequest();
        request.setQuantity(1);
        return request;
    }

    @Test
    void shouldRunCatalogPublicationAndTradeFlow() {
        // Arrange
        Long clothing = category(null, "服装", 10);
        Long tops = category(clothing, "上衣", 5);
        Long shirtId = category(tops, "T恤", 2);
        category(tops, "衬衫", 1);
        template(shirtId, "颜色", true, "红色", "蓝色");
        template(shirtId, "尺码", true, "M", "L");
        template(shirtId, "面料", false, "纯棉");

        // Act
        var tree = categoryQuery.categoryTree();
        var rules = attributeQuery.listAttributeTemplates(shirtId);
        ProductResponse draft = productCmd.publish(shirt(shirtId));
        productCmd.onShelf(draft.getId());
        ProductResponse detail = productQuery.detail(draft.getId());
        var page = productQuery.page(1, 10, "短袖", "ON", shirtId);
        Long red = detail.getSkus().getFirst().getId();
        Long blue = detail.getSkus().getLast().getId();
        UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
        boolean deducted = productCmd.deductStock(red, one());
        login();
        productCmd.offShelf(detail.getId());

        // Assert
        var leaves = tree.getFirst().getChildren().getFirst().getChildren();
        assertEquals(List.of("衬衫", "T恤"), leaves.stream().map(CategoryResponse::getName).toList());
        assertEquals(3, leaves.getLast().getLevel());
        assertEquals(3, rules.size());
        assertTrue(rules.getFirst().getRequired());
        assertFalse(rules.getLast().getSkuDimension());
        assertEquals(List.of("红色", "蓝色"), rules.getFirst().getOptions());
        assertEquals("DRAFT", draft.getStatus());
        assertEquals(3L, jdbc.queryForObject("SELECT seller_id FROM product WHERE id=?", Long.class, draft.getId()));
        verify(users, atLeastOnce()).checkSellerEnabled(10L);
        assertEquals("ON", detail.getStatus());
        assertEquals(2, detail.getSkus().size());
        assertEquals(detail.getSkus(), page.getList().getFirst().getSkus());
        assertTrue(deducted);
        assertEquals(9900L, productQuery.getSku(red).getPrice());
        assertEquals(0, productQuery.getSku(red).getStock());
        assertEquals(10, productQuery.getSku(blue).getStock());
        assertTrue(productQuery.page(1, 10, null, "ON", shirtId).getList().isEmpty());
        assertEquals(1, productQuery.page(1, 10, null, "OFF", shirtId).getTotal());
        UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
        assertEquals(4202, assertThrows(BizException.class, () -> productCmd.deductStock(blue, one())).getCode());
        assertEquals(10, productQuery.getSku(blue).getStock());
    }

    @Test
    void shouldUpdateEveryDescendantWhenPromotingCategory() {
        // Arrange
        Long root = category(null, "服装", 1);
        Long tops = category(root, "上衣", 2);
        Long shirtId = category(tops, "T恤", 3);
        category(shirtId, "短袖", 1);
        category(root, "长裤", 4);
        var change = new CategoryUpdateRequest();
        change.setParentId(0L);
        // Act
        var moved = categoryCmd.updateCategory(tops, change);
        var tree = categoryQuery.categoryTree();
        // Assert
        assertEquals(1, moved.getLevel());
        assertEquals("上衣", moved.getName());
        assertEquals(2, tree.size());
        assertEquals("长裤", tree.getFirst().getChildren().getFirst().getName());
        var shirt = tree.getLast().getChildren().getFirst();
        assertEquals(2, shirt.getLevel());
        assertEquals(3, shirt.getChildren().getFirst().getLevel());
    }

    @Test
    void shouldRecheckNewRulesWithoutChangingDraft() {
        // Arrange
        Long categoryId = category(null, "T恤", 1);
        var draft = productCmd.publish(shirt(categoryId));
        template(categoryId, "产地", true, "兰州");
        // Act
        var error = assertThrows(BizException.class, () -> productCmd.onShelf(draft.getId()));
        // Assert
        assertEquals(4004, error.getCode());
        assertEquals("DRAFT", productQuery.detail(draft.getId()).getStatus());
    }

    @Test
    void shouldNotLetAnotherSellerChangeTheProduct() {
        // Arrange
        var draft = productCmd.publish(shirt(category(null, "T恤", 1)));
        UserContext.set(new LoginUser(22L, 4L, "SELLER", "卖家乙"));
        // Act
        var error = assertThrows(BizException.class, () -> productCmd.onShelf(draft.getId()));
        // Assert
        assertEquals(403, error.getCode());
        assertEquals("DRAFT", productQuery.detail(draft.getId()).getStatus());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollBackEntirePublishWhenSecondSkuFails() {
        // Arrange: 不使用测试事务，让 publish 自己负责回滚。
        Long categoryId = category(null, "回滚用例", 1);
        try {
            var request = shirt(categoryId);
            request.getSkus().getLast().setSpec("x".repeat(129));
            int before = jdbc.queryForObject("SELECT COUNT(*) FROM sku", Integer.class);
            // Act
            assertThrows(DataIntegrityViolationException.class, () -> productCmd.publish(request));
            // Assert
            assertEquals(0, productQuery.page(1, 10, null, null, categoryId).getTotal());
            assertEquals(before, jdbc.queryForObject("SELECT COUNT(*) FROM sku", Integer.class));
        } finally {
            deleteFixture(categoryId);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldSellLastUnitOnceAndRejectNineRequestsWith4202() throws Exception {
        // Arrange: 各命令独立提交，让工作线程能读到初始库存。
        Long categoryId = category(null, "最后一件", 1);
        try {
            var draft = productCmd.publish(shirt(categoryId));
            productCmd.onShelf(draft.getId());
            Long skuId = draft.getSkus().getFirst().getId();
            int buyers = 10;
            CountDownLatch ready = new CountDownLatch(buyers);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = new ArrayList<>();
            // Act
            try (var pool = Executors.newFixedThreadPool(buyers)) {
                for (int i = 0; i < buyers; i++) {
                    results.add(pool.submit(() -> {
                        ready.countDown();
                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("等待并发开始超时");
                        }
                        try {
                            UserContext.set(new LoginUser(20L, 7L, "BUYER", "买家"));
                            return productCmd.deductStock(skuId, one()) ? 0 : -1;
                        } catch (BizException e) {
                            return e.getCode();
                        } finally {
                            UserContext.clear();
                        }
                    }));
                }
                assertTrue(ready.await(10, TimeUnit.SECONDS));
                start.countDown();
                // Assert: 其他错误或异常都必须导致测试失败。
                int sold = 0;
                int rejected = 0;
                for (Future<Integer> result : results) {
                    int code = result.get(15, TimeUnit.SECONDS);
                    if (code == 0) {
                        sold++;
                    } else {
                        assertEquals(4202, code);
                        rejected++;
                    }
                }
                assertEquals(1, sold);
                assertEquals(9, rejected);
                assertEquals(0, productQuery.getSku(skuId).getStock());
            }
        } finally {
            deleteFixture(categoryId);
        }
    }

    private void deleteFixture(Long categoryId) {
        jdbc.update("DELETE FROM sku WHERE product_id IN (SELECT id FROM product WHERE category_id=?)", categoryId);
        jdbc.update("DELETE FROM product WHERE category_id=?", categoryId);
        jdbc.update("DELETE FROM category WHERE id=?", categoryId);
    }
}
