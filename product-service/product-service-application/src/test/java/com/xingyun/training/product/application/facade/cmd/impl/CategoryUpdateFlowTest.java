package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.impl.CategoryDomainFacadeImpl;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 真实执行 Cmd、领域门面、权限及领域规则，只模拟仓储端口。 */
@ExtendWith(MockitoExtension.class)
class CategoryUpdateFlowTest {

    @Mock
    private CategoryRepository repository;

    private CategoryCmdFacadeImpl cmd;
    private Map<Long, Category> nodes;

    /** 每个测试独立准备卖家身份及类目树，不依赖上一个测试的状态。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        UserContext.set(new LoginUser(101L, 101L, "SELLER", "测试卖家"));
        cmd = new CategoryCmdFacadeImpl(new CategoryDomainFacadeImpl(repository), new LoginAccessChecker());
        nodes = new HashMap<>(Map.of(
                10L, node(10L, 0L, 1),
                20L, node(20L, 10L, 2),
                30L, node(30L, 20L, 3),
                35L, node(35L, 30L, 4),
                40L, node(40L, 0L, 1),
                50L, node(50L, 40L, 2),
                60L, node(60L, 10L, 2)));
    }

    /** 登录上下文不得泄漏给其他测试。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 基础信息修改不扫描整树，规范化名称后排除自己查重。 */
    @Test
    void updatesBasicInfoWithoutLoadingWholeTree() {
        // Arrange：原节点在禁用父节点下，省略父编号时仍允许修改基础信息。
        nodes.get(10L).setStatus(CommonStatus.DISABLED);
        stubReads();
        simulateUpdates();
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" 新名称 ");
        request.setSort(-2);
        request.setStatus(0);

        // Act：同时修改三个基础字段，保留父编号和层级。
        CategoryResponse response = cmd.update(20L, request);

        // Assert：禁用不会级联，其他节点没有被写入。
        assertEquals("新名称", response.getName());
        assertEquals(-2, response.getSort());
        assertEquals(0, response.getStatus());
        assertEquals(10L, response.getParentId());
        assertEquals(2, response.getLevel());
        assertEquals(CommonStatus.ENABLED, nodes.get(30L).getStatus());
        verify(repository).existsSiblingName(10L, "新名称", 20L);
        verify(repository, never()).findAll();
        verify(repository, times(1)).update(anyLong(), any());
    }

    /** 正常向深处移动时一次加载整树，目标和全部子孙层级一起变更。 */
    @Test
    void movesSubtreeUsingOneSnapshotAndFinalName() {
        // Arrange：打乱快照顺序，目标原层级 2，新父 50 的层级为 2。
        stubReads();
        stubSnapshot();
        simulateUpdates();
        CategoryUpdateRequest request = moveTo(50L);
        request.setName(" 移动后名称 ");

        // Act：目标变为 3 级，子孙从 3/4 级变为 4/5 级。
        CategoryResponse response = cmd.update(20L, request);

        // Assert：查重使用新父和最终名称，而不是原父或未去空格名称。
        assertEquals(50L, response.getParentId());
        assertEquals(3, response.getLevel());
        assertEquals("移动后名称", response.getName());
        assertEquals(4, nodes.get(30L).getLevel());
        assertEquals(5, nodes.get(35L).getLevel());
        assertEquals(20L, nodes.get(30L).getParentId());
        assertEquals(30L, nodes.get(35L).getParentId());
        assertEquals(2, nodes.get(60L).getLevel());
        verify(repository).existsSiblingName(50L, "移动后名称", 20L);
        verify(repository, times(1)).findAll();
        verify(repository, times(3)).update(anyLong(), any());
        verify(repository, never()).findById(50L);
    }

    /** parentId=0 明确移动到顶级，禁用子孙也必须调整层级但不改变状态。 */
    @Test
    void movesSubtreeToRootAndIncludesDisabledDescendants() {
        // Arrange：禁用中间子节点也不能导致其后代丢失。
        nodes.get(30L).setStatus(CommonStatus.DISABLED);
        stubReads();
        stubSnapshot();
        simulateUpdates();

        // Act：整棵子树向上移动一级。
        CategoryResponse response = cmd.update(20L, moveTo(0L));

        // Assert：编号 0 不是数据库记录，不查询虚构的父类目。
        assertEquals(0L, response.getParentId());
        assertEquals(1, response.getLevel());
        assertEquals(2, nodes.get(30L).getLevel());
        assertEquals(3, nodes.get(35L).getLevel());
        assertEquals(CommonStatus.DISABLED, nodes.get(30L).getStatus());
        verify(repository, never()).findById(0L);
        verify(repository, times(3)).update(anyLong(), any());
    }

    /** 换到同层父节点时只写目标，子孙层级没变化就不逐个调用更新。 */
    @Test
    void skipsDescendantUpdatesWhenLevelDeltaIsZero() {
        // Arrange：新旧父节点 40/10 都为一级。
        stubReads();
        stubSnapshot();
        simulateUpdates();

        // Act：仅切换父编号。
        CategoryResponse response = cmd.update(20L, moveTo(40L));

        // Assert：子孙层级及其他分支保持原值。
        assertEquals(40L, response.getParentId());
        assertEquals(2, response.getLevel());
        assertEquals(3, nodes.get(30L).getLevel());
        verify(repository, times(1)).update(eq(20L), any());
        verify(repository, times(1)).update(anyLong(), any());
    }

    /** 空请求或最终字段没有变化时，确认目标存在后直接返回，不查重或写库。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void returnsExistingCategoryWithoutWritesWhenUnchanged(boolean provideSameValues) {
        // Arrange：没有变化与没有提供字段具有相同的无效写入处理。
        stubReads();
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        if (provideSameValues) {
            request.setName(" 类目20 ");
            request.setSort(5);
            request.setStatus(1);
        }

        // Act：不应执行仓储 update。
        CategoryResponse response = cmd.update(20L, request);

        // Assert：返回原值，只有一次目标查询。
        assertEquals("类目20", response.getName());
        verify(repository).findById(20L);
        verifyNoMoreInteractions(repository);
    }

    /** 显式提交原父编号仍须检查父状态，未传父编号的语义另有测试。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void checksExplicitOriginalParentEvenWhenNoFieldsChange(boolean enabled) {
        // Arrange：目标原父是 10，本次显式再次提交 10。
        nodes.get(10L).setStatus(enabled ? CommonStatus.ENABLED : CommonStatus.DISABLED);
        stubReads();

        // Act + Assert：已禁用的显式父被拒；启用时保持不变，不扫描或写入。
        if (enabled) {
            assertEquals(10L, cmd.update(20L, moveTo(10L)).getParentId());
        } else {
            assertCode(ErrorCode.FORBIDDEN, () -> cmd.update(20L, moveTo(10L)));
        }
        verify(repository).findById(20L);
        verify(repository).findById(10L);
        verifyNoMoreInteractions(repository);
    }

    /** 权限先于一切仓储访问，买家和无登录态都不能执行修改。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsUnauthorizedCallerWithoutRepositoryAccess(boolean buyer) {
        // Arrange：分别准备买家身份或缺失上下文。
        if (buyer) {
            UserContext.set(new LoginUser(202L, 202L, "BUYER", "测试买家"));
        } else {
            UserContext.clear();
        }

        // Act + Assert：返回精确业务码，无任何仓储副作用。
        assertCode(buyer ? ErrorCode.FORBIDDEN : ErrorCode.UNAUTHORIZED,
                () -> cmd.update(20L, moveTo(0L)));
        verifyNoInteractions(repository);
    }

    /** 编号、请求对象、父编号、名称和状态非法时都在写入前失败。 */
    @ParameterizedTest
    @ValueSource(strings = {"nullId", "zeroId", "negativeId", "nullRequest", "negativeParent",
            "blankName", "emptyName", "longName", "negativeStatus", "unknownStatus"})
    void rejectsInvalidInputBeforeReadingRepository(String input) {
        // Arrange：每次只破坏一个请求条件。
        Long id = 20L;
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        switch (input) {
            case "nullId" -> id = null;
            case "zeroId" -> id = 0L;
            case "negativeId" -> id = -1L;
            case "nullRequest" -> request = null;
            case "negativeParent" -> request.setParentId(-1L);
            case "blankName" -> request.setName("  \t ");
            case "emptyName" -> request.setName("");
            case "longName" -> request.setName("名".repeat(65));
            case "negativeStatus" -> request.setStatus(-1);
            case "unknownStatus" -> request.setStatus(2);
            default -> throw new AssertionError("未覆盖的输入：" + input);
        }
        Long invalidId = id;
        CategoryUpdateRequest invalidRequest = request;

        // Act + Assert：不依赖数据库截断名称，也不把未知状态默认转成禁用。
        assertCode(ErrorCode.PARAM_ERROR, () -> cmd.update(invalidId, invalidRequest));
        verifyNoInteractions(repository);
    }

    /** 名称正好 64 字符是合法边界，按规范化后名称判断长度。 */
    @Test
    void acceptsNameAtMaximumLength() {
        // Arrange：包含首尾空格，但规范化后正好 64 字符。
        stubReads();
        simulateUpdates();
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" " + "名".repeat(64) + " ");

        // Act + Assert：完整保留，没有依赖数据库截断。
        assertEquals("名".repeat(64), cmd.update(20L, request).getName());
    }

    /** 即使是空修改，也必须确认目标存在。 */
    @Test
    void rejectsMissingTargetForEmptyRequest() {
        // Arrange：999 不存在。
        stubReads();

        // Act + Assert：不能将空请求当作直接成功的理由。
        assertCode(ErrorCode.CATEGORY_NOT_FOUND, () -> cmd.update(999L, new CategoryUpdateRequest()));
        verify(repository).findById(999L);
        verifyNoMoreInteractions(repository);
    }

    /** 防环、父节点缺失和禁用都发生在查重及写入之前。 */
    @ParameterizedTest
    @CsvSource({"20, 4003", "30, 4003", "35, 4003", "999, 4001", "40, 403"})
    void rejectsInvalidMoveBeforeAnyWrite(long parentId, int expectedCode) {
        // Arrange：40 被禁用，但其他分支仍启用。
        nodes.get(40L).setStatus(CommonStatus.DISABLED);
        stubReads();
        stubSnapshot();

        // Act：均为要改变父节点的请求。
        BizException exception = assertThrows(BizException.class, () -> cmd.update(20L, moveTo(parentId)));

        // Assert：失败时目标及子孙保持原来的结构与层级。
        assertEquals(expectedCode, exception.getCode());
        assertEquals(10L, nodes.get(20L).getParentId());
        assertEquals(2, nodes.get(20L).getLevel());
        assertEquals(3, nodes.get(30L).getLevel());
        verify(repository, never()).existsSiblingName(any(), any(), any());
        verify(repository, never()).update(anyLong(), any());
    }

    /** 移动或单独改名均对最终父编号与规范化名称查重，且必须排除自己。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsDuplicateFinalSiblingNameBeforeUpdating(boolean moving) {
        // Arrange：控制同级名称冲突；移动时使用新父编号，否则使用原父编号。
        stubReads();
        if (moving) {
            stubSnapshot();
        }
        Long finalParent = moving ? 40L : 10L;
        when(repository.existsSiblingName(finalParent, "重名", 20L)).thenReturn(true);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" 重名 ");
        if (moving) {
            request.setParentId(finalParent);
        }

        // Act + Assert：任何字段都不应在查重通过前写入。
        assertCode(ErrorCode.CATEGORY_NAME_EXISTS, () -> cmd.update(20L, request));
        assertEquals("类目20", nodes.get(20L).getName());
        assertEquals(10L, nodes.get(20L).getParentId());
        verify(repository).existsSiblingName(finalParent, "重名", 20L);
        verify(repository, never()).update(anyLong(), any());
    }

    /** 省略字段不会被 Cmd 用最初读取的旧值重新覆盖。 */
    @Test
    void updatesOnlyExplicitBasicFieldsInConsumer() {
        // Arrange：在模拟仓储真正执行 Consumer 前，模拟排序已被其他操作更新。
        stubReads();
        doAnswer(invocation -> {
            Category current = nodes.get(invocation.getArgument(0, Long.class));
            current.setSort(88);
            Consumer<Category> consumer = invocation.getArgument(1);
            consumer.accept(current);
            return null;
        }).when(repository).update(anyLong(), any());
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName("新名称");

        // Act：请求未提供 sort。
        CategoryResponse response = cmd.update(20L, request);

        // Assert：只改名称，保留仓储当前读取到的排序；这不等于已解决并发树移动。
        assertEquals("新名称", response.getName());
        assertEquals(88, response.getSort());
    }

    /** 模拟按编号读取；未配置不存在的编号也返回空 Optional。 */
    private void stubReads() {
        when(repository.findById(anyLong())).thenAnswer(invocation ->
                Optional.ofNullable(nodes.get(invocation.getArgument(0, Long.class))));
    }

    /** 顺序打乱的全量快照，验证规则不依赖父节点先出现在列表中。 */
    private void stubSnapshot() {
        when(repository.findAll()).thenReturn(List.of(nodes.get(35L), nodes.get(30L), nodes.get(50L),
                nodes.get(20L), nodes.get(40L), nodes.get(60L), nodes.get(10L)));
    }

    /** 只模拟仓储执行 Consumer，不把本测试当作数据库或事务验证。 */
    private void simulateUpdates() {
        doAnswer(invocation -> {
            Consumer<Category> consumer = invocation.getArgument(1);
            consumer.accept(nodes.get(invocation.getArgument(0, Long.class)));
            return null;
        }).when(repository).update(anyLong(), any());
    }

    /** 构造只指定父编号的移动请求。 */
    private CategoryUpdateRequest moveTo(Long parentId) {
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(parentId);
        return request;
    }

    /** 精确验证失败原因，避免其他异常被误认为符合预期。 */
    private void assertCode(ErrorCode expected, Runnable action) {
        BizException exception = assertThrows(BizException.class, action::run);
        assertEquals(expected.getCode(), exception.getCode());
    }

    /** 构造启用节点，排序 5 便于测试归零、负排序和不修改语义。 */
    private Category node(Long id, Long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setName("类目" + id);
        category.setSort(5);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }
}
