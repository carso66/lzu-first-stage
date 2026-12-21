package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.infrastructure.db.repository.AttributeTemplateRepositoryImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;

/** 通过真实 Cmd 代理和 H2 验证应用编排、提交与回滚；测试自身不使用 @Transactional。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:attribute_template_application_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
class AttributeTemplateApplicationIntegrationTest {
    @Autowired
    private AttributeTemplateCmdFacade cmd;
    @Autowired
    private AttributeTemplateQueryFacade query;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 默认执行真实仓储；仅在指定测试注入写后故障或模拟查重竞争窗口。 */
    @SpyBean
    private AttributeTemplateRepositoryImpl templateRepository;

    private Category clothing;
    private Category digital;

    /** 准备数据已独立提交，不跟随后续 Cmd 失败一起回滚而导致假通过。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
        clothing = categoryRepository.save(CategoryDomainService.create("服装", null, 0));
        digital = categoryRepository.save(CategoryDomainService.create("数码", null, 0));
        UserContext.set(new LoginUser(101L, 901L, "SELLER", "测试卖家"));
    }

    /** 显式清理独立测试库和 ThreadLocal，不通过测试事务回滚清理。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
    }

    /** 禁用类目允许建模板；方法返回后从事务外读取到完整提交结果。 */
    @Test
    void commitsTemplateUnderDisabledCategoryWithFullResponse() {
        categoryRepository.update(clothing.getId(), category -> category.setStatus(CommonStatus.DISABLED));
        AttributeTemplateCreateRequest request = request(clothing.getId(), " 颜色 ");
        request.setOptions(Arrays.asList("红", "a\"b", null, "  ", "红"));
        request.setSkuDimension(true);
        request.setRequired(true);
        assertTrue(AopUtils.isAopProxy(cmd));

        AttributeTemplateResponse response = cmd.create(request);

        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertNotNull(response.getId());
        assertEquals(clothing.getId(), response.getCategoryId());
        assertEquals("颜色", response.getName());
        assertEquals(request.getOptions(), response.getOptions());
        assertTrue(response.getSkuDimension());
        assertTrue(response.getRequired());
        assertEquals(" 颜色 ", request.getName());
        AttributeTemplate loaded = templateRepository.findById(response.getId()).orElseThrow();
        assertEquals(response.getOptions(), loaded.getOptions());
        assertEquals(loaded.getCreatedAt(), loaded.getUpdatedAt());
        assertNotNull(loaded.getCreatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, loaded.getVersion());
        assertEquals(CommonStatus.DISABLED, categoryRepository.findById(clothing.getId()).orElseThrow().getStatus());
        assertEquals(1, countTemplates());
    }

    /** 直接调用 Spring Cmd 也限制买家；拒绝后数据库没有新增记录。 */
    @Test
    void rejectsBuyerWithoutPersisting() {
        UserContext.set(new LoginUser(202L, 902L, "BUYER", "测试买家"));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.create(request(clothing.getId(), "颜色")));
        assertEquals(0, countTemplates());
    }

    /** 类目不存在时退出用例，不会留下模板记录。 */
    @Test
    void rejectsMissingCategoryWithoutPersisting() {
        assertCode(ErrorCode.CATEGORY_NOT_FOUND, () -> cmd.create(request(Long.MAX_VALUE, "颜色")));
        assertEquals(0, countTemplates());
    }

    /** 同类目规范化名称冲突为 409；其他类目的同名模板仍然允许。 */
    @Test
    void rejectsDuplicateOnlyInSameCategory() {
        AttributeTemplateResponse first = cmd.create(request(clothing.getId(), "颜色"));
        assertCode(ErrorCode.CONFLICT, () -> cmd.create(request(clothing.getId(), " 颜色 ")));
        AttributeTemplateResponse other = cmd.create(request(digital.getId(), "颜色"));
        assertNotEquals(first.getId(), other.getId());
        assertEquals(2, countTemplates());
    }

    /** 查询对买家开放，保留稳定编号顺序，未匹配类目返回空列表而非不存在异常。 */
    @Test
    void listsAllAndFilteredTemplatesForBuyer() {
        AttributeTemplateResponse first = cmd.create(request(clothing.getId(), "颜色"));
        AttributeTemplateResponse second = cmd.create(request(digital.getId(), "功率"));
        AttributeTemplateResponse third = cmd.create(request(clothing.getId(), "尺码"));
        UserContext.set(new LoginUser(202L, 902L, "BUYER", "测试买家"));

        List<AttributeTemplateResponse> all = query.list(null);
        assertEquals(List.of(first.getId(), second.getId(), third.getId()), ids(all));
        assertEquals(List.of(first.getId(), third.getId()), ids(query.list(clothing.getId())));
        assertTrue(query.list(Long.MAX_VALUE).isEmpty());
        assertTrue(all.getFirst().getOptions().isEmpty());
        assertFalse(all.getFirst().getSkuDimension());
        assertFalse(all.getFirst().getRequired());
    }

    /** 查重通过后仍可能被数据库拦截；此处模拟该窗口，不冒充真实并发压测。 */
    @Test
    void keepsUniqueConstraintWhenPrecheckMissesConflict() {
        AttributeTemplateResponse first = cmd.create(request(clothing.getId(), "颜色"));
        // 仅让预检查“没看见”已有记录；实际 insert 和唯一索引均仍使用真实 H2。
        doReturn(false).when(templateRepository).existsByCategoryIdAndName(clothing.getId(), "颜色");

        assertThrows(DuplicateKeyException.class, () -> cmd.create(request(clothing.getId(), "颜色")));
        assertEquals(1, countTemplates());
        assertEquals(List.of(first.getId()), ids(query.list(clothing.getId())));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    /** SQL 确实写入后注入运行时异常，经 Cmd 代理退出后再查库，必须已回滚。 */
    @Test
    void rollsBackRealInsertWhenFailureOccursAfterSave() {
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        AtomicBoolean observedInsert = new AtomicBoolean();
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR, "测试注入：真实保存后失败");
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            AttributeTemplate saved = (AttributeTemplate) invocation.callRealMethod();
            assertNotNull(saved.getId());
            // 事务内可见一条新增，排除“压根没写入”导致回滚测试假通过。
            assertEquals(1, countTemplates());
            observedInsert.set(true);
            throw failure;
        }).when(templateRepository).save(any(AttributeTemplate.class));

        assertSame(failure, assertThrows(BizException.class,
                () -> cmd.create(request(clothing.getId(), "颜色"))));
        assertTrue(observedInsert.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(0, countTemplates());
        assertTrue(query.list(null).isEmpty());
        assertTrue(categoryRepository.findById(clothing.getId()).isPresent());
        assertTrue(categoryRepository.findById(digital.getId()).isPresent());
    }

    /** 不设置默认字段，便于验证真实领域规则与保存读取链路。 */
    private AttributeTemplateCreateRequest request(Long categoryId, String name) {
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(categoryId);
        request.setName(name);
        return request;
    }

    /** 直接查库而非复用内存对象，调用结束后的检查运行在业务事务之外。 */
    private int countTemplates() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM attribute_template", Integer.class);
    }

    /** 保持实际返回顺序，不在测试中重新排序。 */
    private List<Long> ids(List<AttributeTemplateResponse> responses) {
        return responses.stream().map(AttributeTemplateResponse::getId).toList();
    }

    /** 此处验证应用业务码，不将其写成尚未执行的 HTTP 状态码验收。 */
    private void assertCode(ErrorCode code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action).getCode());
    }
}
