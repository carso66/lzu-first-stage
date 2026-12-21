package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.CategoryDomainFacadeImpl;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.bouncycastle.pqc.jcajce.provider.BIKE;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


/**
 * 验证新增类目的应用编排
 * 真实执行门面和领域规则，仅模拟仓储。
 */
@ExtendWith(MockitoExtension.class)
class CategoryCreateFlowTest {

    /** 模拟仓储，控制查询结果并记录调用情况。 */
    @Mock
    private CategoryRepository categoryRepository;

    /** 被测对象，使用真实业务实现 */
    private CategoryCmdFacadeImpl categoryCmdFacade;

    /** 每个测试开始前，重新连接两个真实门面 */
    @BeforeEach
    void setUp() {
        CategoryDomainFacadeImpl domainFacade =
                new CategoryDomainFacadeImpl(categoryRepository);

        categoryCmdFacade = new CategoryCmdFacadeImpl(domainFacade, new LoginAccessChecker());

        // 原有业务测试显式使用卖家身份，不能靠缺失上下文默认放行。
        UserContext.clear();
        UserContext.set(new LoginUser(101L, 101L, "SELLER", "测试卖家"));
    }

    /** ThreadLocal 必须逐个测试清理，避免身份泄漏到其他用例。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 买家即使已经登录，也必须在任何仓储访问之前被拒绝。 */
    @Test
    void rejectsBuyerBeforeReadingOrWritingRepository() {
        // Arrange：提供完整合法请求，避免测试被参数错误提前拦截。
        UserContext.set(new LoginUser(202L, 202L, "BUYER", "测试买家"));

        // Act：直接调用 Cmd，验证权限不只存在于 HTTP 入口。
        BizException exception = assertThrows(BizException.class,
                () -> categoryCmdFacade.create(request(20L, "买家不应创建的类目")));

        // Assert：明确无权限，连父节点查询和查重都没有执行。
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verifyNoInteractions(categoryRepository);
    }

    /** 本地调用缺少登录态时明确拒绝，不能因为未经过拦截器而默认放行。 */
    @Test
    void rejectsMissingLoginBeforeReadingOrWritingRepository() {
        // Arrange：模拟没有登录上下文的本地调用。
        UserContext.clear();

        // Act：未登录与已登录但无权限使用不同业务码。
        BizException exception = assertThrows(BizException.class,
                () -> categoryCmdFacade.create(request(0L, "未登录不应创建的类目")));

        // Assert：直接 Cmd 调用同样受保护。
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), exception.getCode());
        verifyNoInteractions(categoryRepository);
    }

    /** 创建独立请求，省略排序和状态以验证默认值。 */
    private CategoryCreateRequest request(Long parentId, String name) {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setParentId(parentId);
        request.setName(name);
        return request;
    }

    /**
     * 模拟保存成功后的编号回填
     * 此处不执行 SQL，真实落库已经由 H2 集成测试验证。
     */
    private void simulateSuccessfulSave() {
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> {
                    Category category = invocation.getArgument(0);
                    category.setId(100L);
                    return category;
                });
    }

    /** 省略父编号时创建顶级类目，并返回正确响应。 */
    @Test
    void createsRootCategory() {
        // Arrange: 名称包含首尾空格，父编号未传
        CategoryCreateRequest request = request(null, " 服装 ");
        simulateSuccessfulSave();

        // Act: 执行完整的应用创建流程
        CategoryResponse response = categoryCmdFacade.create(request);

        // Assert：检查编号、规范化名称和默认字段
        assertEquals(100L, response.getId());
        assertEquals("服装", response.getName());
        assertEquals(0L, response.getParentId());
        assertEquals(1, response.getLevel());
        assertEquals(0, response.getSort());
        assertEquals(1, response.getStatus());
        assertTrue(response.getChildren().isEmpty());

        // Assert: 顶级不查父节点，查重使用去掉空格后的名称
        verify(categoryRepository, never()).findById(any());
        verify(categoryRepository).existsSiblingName(0L, "服装", null);
        verify(categoryRepository).save(any(Category.class));
    }

    /** 指定有效父类目后，正确创建按子类目 */
    @Test
    void createsChildCategory() {
        // Arrange: 父类目编号为 20， 位于第2层，且已启用
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.ENABLED);

        // 打桩
        when(categoryRepository.findById(20L))
                .thenReturn(Optional.of(parent));
        simulateSuccessfulSave();

        CategoryCreateRequest request = request(20L, "T恤");
        request.setSort(5);

        // Act
        CategoryResponse response = categoryCmdFacade.create(request);

        // Assert:子类目继承父编号，层级为父层级 + 1
        assertEquals(100L, response.getId());
        assertEquals("T恤", response.getName());
        assertEquals(20L, response.getParentId());
        assertEquals(3, response.getLevel());
        assertEquals(5, response.getSort());
        assertEquals(1, response.getStatus());

        // Assert: 确实查询了父类目，并在该父节点下查重
        verify(categoryRepository).findById(20L);
        verify(categoryRepository).existsSiblingName(20L, "T恤", null);
        verify(categoryRepository).save(any(Category.class));
    }

    /** 指定的父类目不存在时，不能降级成创建顶级类目。*/
    @Test
    void rejectMissingParent() {
        // Arrange: 模拟按编号查询无结果
        when(categoryRepository.findById(999L))
                .thenReturn(Optional.empty());
        CategoryCreateRequest request = request(999L, "T恤");

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> categoryCmdFacade.create(request)
        );

        // Assert: 明确提示不存在，并阻止保存
        assertEquals(
                ErrorCode.CATEGORY_NOT_FOUND.getCode(),
                exception.getCode()
        );
        verify(categoryRepository, never()).save(any(Category.class));
    }

    /** 父类目已禁用时，不允许创建子类目 */
    @Test
    void rejectsDisabledParent() {
        // Arrange: 父类目存在，但状态禁用
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.DISABLED);

        // 打桩
        when(categoryRepository.findById(20L))
                .thenReturn(Optional.of(parent));
        CategoryCreateRequest request = request(20L, "T恤");

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> categoryCmdFacade.create(request)
        );

        // Assert: 禁用状态被拦截，不执行保存
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    /** 查到同级重名时，必须拒绝且不继续保存。 */
    @Test
    void rejectsDuplicateSiblingName() {
        // Arrange: 模拟顶级下已有“服装”
        when(categoryRepository.existsSiblingName(0L, "服装", null))
                .thenReturn(true);
        CategoryCreateRequest request = request(0L, " 服装 ");

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> categoryCmdFacade.create(request)
        );

        // Assert: 返回重名错误，且确实没有执行保存
        assertEquals(
                ErrorCode.CATEGORY_NAME_EXISTS.getCode(),
                exception.getCode()
        );
        verify(categoryRepository, never()).save(any(Category.class));
    }
}

