package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.impl.AttributeTemplateDomainFacadeImpl;
import com.xingyun.training.product.application.facade.domain.impl.CategoryDomainFacadeImpl;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 真实连接 Cmd、两个 DomainFacade、权限检查、领域规则和转换器，仅 Mock 仓储。 */
@ExtendWith(MockitoExtension.class)
class AttributeTemplateCreateFlowTest {
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private AttributeTemplateRepository templateRepository;
    private AttributeTemplateDomainFacadeImpl templateDomainFacade;
    private AttributeTemplateCmdFacadeImpl cmd;

    /** 每条测试显式设置身份，不通过缺失上下文默认放行。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        UserContext.set(new LoginUser(101L, 901L, "SELLER", "测试卖家"));
        templateDomainFacade = new AttributeTemplateDomainFacadeImpl(templateRepository);
        cmd = new AttributeTemplateCmdFacadeImpl(new CategoryDomainFacadeImpl(categoryRepository),
                templateDomainFacade, new LoginAccessChecker());
    }

    /** 防止 ThreadLocal 影响其他测试；本用例不把任何身份编号当成 sellerId 使用。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 名称先规范化，按类目存在 → 同类目查重 → 保存的顺序执行，默认字段来自领域服务。 */
    @Test
    void createsWithDefaultsAndChecksNormalizedNameInOrder() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category(CommonStatus.ENABLED)));
        simulateSuccessfulSave();
        AttributeTemplateCreateRequest request = request(10L, " 颜色 ");
        AttributeTemplateResponse response = cmd.create(request);

        assertEquals(100L, response.getId());
        assertEquals(10L, response.getCategoryId());
        assertEquals("颜色", response.getName());
        assertTrue(response.getOptions().isEmpty());
        assertFalse(response.getSkuDimension());
        assertFalse(response.getRequired());
        assertEquals(" 颜色 ", request.getName());
        InOrder order = inOrder(categoryRepository, templateRepository);
        order.verify(categoryRepository).findById(10L);
        order.verify(templateRepository).existsByCategoryIdAndName(10L, "颜色");
        order.verify(templateRepository).save(any(AttributeTemplate.class));
        verifyNoMoreInteractions(categoryRepository, templateRepository);
    }

    /** 不照搬类目启用规则；保留特殊成员和显式标记，同时不修改输入类目或列表。 */
    @Test
    void createsUnderDisabledCategoryWithoutChangingInputs() {
        Category disabled = category(CommonStatus.DISABLED);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(disabled));
        AttributeTemplateCreateRequest request = request(10L, "颜色");
        request.setOptions(new ArrayList<>(Arrays.asList("红", null, "  ", "红")));
        request.setSkuDimension(true);
        request.setRequired(true);
        when(templateRepository.save(any(AttributeTemplate.class))).thenAnswer(invocation -> {
            AttributeTemplate template = invocation.getArgument(0);
            assertNotSame(request.getOptions(), template.getOptions());
            template.setId(100L);
            return template;
        });

        AttributeTemplateResponse response = cmd.create(request);
        assertEquals(request.getOptions(), response.getOptions());
        assertTrue(response.getSkuDimension());
        assertTrue(response.getRequired());
        assertEquals(CommonStatus.DISABLED, disabled.getStatus());
        response.getOptions().add("仅响应增加");
        assertEquals(4, request.getOptions().size());
    }

    /** 买家合法请求为 403，非法请求也先返回 403，且两种情况都不访问任何仓储。 */
    @Test
    void rejectsBuyerBeforeParametersAndRepositories() {
        UserContext.set(new LoginUser(202L, 902L, "BUYER", "测试买家"));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.create(request(10L, "颜色")));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.create(null));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 本地调用没有登录上下文也不能绕过权限；检查发生在输入与查库之前。 */
    @Test
    void rejectsMissingLoginBeforeParametersAndRepositories() {
        UserContext.clear();
        assertCode(ErrorCode.UNAUTHORIZED, () -> cmd.create(request(10L, "颜色")));
        assertCode(ErrorCode.UNAUTHORIZED, () -> cmd.create(null));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 直接调用应用入口也应拒绝空请求，而不是依赖 HTTP 的 @Valid。 */
    @Test
    void rejectsNullRequestWithoutAccessingRepositories() {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.create(null));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 所属类目编号必须是正整数，不能将 0 或 null 当作类目树的顶级虚拟节点。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, Long.MIN_VALUE})
    void rejectsInvalidCategoryIdBeforeReading(Long categoryId) {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.create(request(categoryId, "颜色")));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 名称校验在读取类目前执行；与领域规则使用同一长度常量和 trim 语义。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " \t "})
    void rejectsInvalidNameBeforeReading(String name) {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.create(request(10L, name)));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 去空格后仍为 65 字符时拒绝，不访问类目或模板仓储。 */
    @Test
    void rejects65CharacterNameBeforeReading() {
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.create(request(10L, " " + "名".repeat(65) + " ")));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 长度以规范化后为准，不能因为原始请求含首尾空格就误拒绝合法 64 字符名称。 */
    @Test
    void accepts64CharacterNameAfterTrimming() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category(CommonStatus.ENABLED)));
        simulateSuccessfulSave();
        String name = "名".repeat(64);
        assertEquals(name, cmd.create(request(10L, " " + name + " ")).getName());
        verify(templateRepository).existsByCategoryIdAndName(10L, name);
    }

    /** 类目缺失立即停止，不继续模板查重或保存。 */
    @Test
    void rejectsMissingCategoryBeforeAccessingTemplateRepository() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());
        assertCode(ErrorCode.CATEGORY_NOT_FOUND, () -> cmd.create(request(10L, "颜色")));
        verify(categoryRepository).findById(10L);
        verifyNoMoreInteractions(categoryRepository);
        verifyNoInteractions(templateRepository);
    }

    /** 同类目重名只查一次，使用规范化名称，冲突时不保存。 */
    @Test
    void rejectsDuplicateNormalizedNameWithoutSaving() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category(CommonStatus.ENABLED)));
        when(templateRepository.existsByCategoryIdAndName(10L, "颜色")).thenReturn(true);
        assertCode(ErrorCode.CONFLICT, () -> cmd.create(request(10L, " 颜色 ")));
        verify(templateRepository).existsByCategoryIdAndName(10L, "颜色");
        verifyNoMoreInteractions(templateRepository);
    }

    /** 保存失败原样抛出，不能返回一个还没落库的成功响应。 */
    @Test
    void propagatesPersistenceFailure() {
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category(CommonStatus.ENABLED)));
        IllegalStateException failure = new IllegalStateException("测试注入保存失败");
        when(templateRepository.save(any(AttributeTemplate.class))).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> cmd.create(request(10L, "颜色"))));
    }

    /** 单聚合门面同样只接收未保存的模板，非法对象不能先触发查重。 */
    @Test
    void domainFacadeRejectsNullAndAlreadySavedAggregate() {
        assertCode(ErrorCode.PARAM_ERROR, () -> templateDomainFacade.create(null));
        AttributeTemplate existing = new AttributeTemplate();
        existing.setId(100L);
        assertCode(ErrorCode.PARAM_ERROR, () -> templateDomainFacade.create(existing));
        verifyNoInteractions(categoryRepository, templateRepository);
    }

    /** 这里只模拟仓储生成编号，真实 JSON 和元数据另由 H2 验证。 */
    private void simulateSuccessfulSave() {
        when(templateRepository.save(any(AttributeTemplate.class))).thenAnswer(invocation -> {
            AttributeTemplate template = invocation.getArgument(0);
            template.setId(100L);
            return template;
        });
    }

    /** 类目字段只提供创建模板所需信息，不引入层级或父节点启用的新规则。 */
    private Category category(CommonStatus status) {
        Category category = new Category();
        category.setId(10L);
        category.setName("服装");
        category.setStatus(status);
        return category;
    }

    /** 每次独立构造请求，未提供的可选字段保留 null，以验证领域默认值。 */
    private AttributeTemplateCreateRequest request(Long categoryId, String name) {
        AttributeTemplateCreateRequest request = new AttributeTemplateCreateRequest();
        request.setCategoryId(categoryId);
        request.setName(name);
        return request;
    }

    /** 所有失败断言精确到业务码，不能用任意异常代替预期分支。 */
    private void assertCode(ErrorCode code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action).getCode());
    }
}
