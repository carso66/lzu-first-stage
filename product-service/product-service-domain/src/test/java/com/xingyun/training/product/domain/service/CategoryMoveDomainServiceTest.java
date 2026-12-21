package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 类目移动的纯领域测试：只计算内存计划，不启动 Spring 或数据库。
 * */
class CategoryMoveDomainServiceTest {

    /** 移到更深的分支时，目标及全部子孙统一增加层级，其他分支不在计划中。 */
    @Test
    void movesEntireSubtreeDeeperWithoutChangingSource() {
        // Arrange：20 原来是二级，将它挂到二级节点 50 下，新层级应为三级。
        Map<Long, Category> nodes = categoryNodes();
        Map<Long, List<Object>> before = snapshot(nodes);

        // Act：只生成计划，不直接 setLevel 或 setParentId。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(20L, 50L, nodes);

        // Assert：整棵子树加 1，兄弟、旧父节点和新父节点均不需要调整层级。
        assertEquals(Map.of(20L, 3, 30L, 4, 35L, 5), levels);
        assertEquals(before, snapshot(nodes));
    }

    /** 移到顶级时，目标变成一级，子孙统一减去相同差值。 */
    @Test
    void movesEntireSubtreeToRoot() {
        // Arrange：原来的层级分别为 2、3、4。
        Map<Long, Category> nodes = categoryNodes();

        // Act：0 是顶级父编号，不要求快照中存在编号为 0 的类目。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(20L, 0L, nodes);

        // Assert：不能只改目标，否则子孙层级将与实际路径不一致。
        assertEquals(Map.of(20L, 1, 30L, 2, 35L, 3), levels);
    }

    /** 换到同层父节点时，差值为 0，仍正确给出子树计划。 */
    @Test
    void keepsLevelsWhenNewParentHasSameLevel() {
        // Arrange：旧父 10 和新父 40 都是一级节点。
        Map<Long, Category> nodes = categoryNodes();

        // Act：只换父节点，不提高或降低层级。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(20L, 40L, nodes);

        // Assert：后续持久化层可据此只更新实际发生变化的字段。
        assertEquals(Map.of(20L, 2, 30L, 3, 35L, 4), levels);
    }

    /** 移动叶子时只包含它自己；移到祖先下也是合法操作。 */
    @Test
    void movesLeafToAncestor() {
        // Arrange：35 原来是四级叶子。
        Map<Long, Category> nodes = categoryNodes();

        // Act：移到一级祖先 10 下。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(35L, 10L, nodes);

        // Assert：新层级为 2，没有其他节点需要随动。
        assertEquals(Map.of(35L, 2), levels);
    }

    /** 禁用的目标和子孙也必须随树移动，不能被过滤或被自动启用。 */
    @Test
    void includesDisabledNodesAndPreservesTheirStatus() {
        // Arrange：只要求新父启用，不自行增加“禁用节点不可移动”的限制。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(20L).setStatus(CommonStatus.DISABLED);
        nodes.get(30L).setStatus(CommonStatus.DISABLED);
        Map<Long, List<Object>> before = snapshot(nodes);

        // Act：向上移动整个子树。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(20L, 0L, nodes);

        // Assert：禁用节点仍在计划中，原对象的状态和其他字段都保持不变。
        assertEquals(Map.of(20L, 1, 30L, 2, 35L, 3), levels);
        assertEquals(before, snapshot(nodes));
    }

    /** 调用者不能意外篡改已经计算完成的计划。 */
    @Test
    void returnsReadOnlyPlan() {
        // Arrange + Act：取得正常计算结果。
        Map<Long, Integer> levels = CategoryDomainService.calculateLevelsAfterMove(
                20L, 0L, categoryNodes());

        // Assert：修改只读结果会失败，而不是改变既有计划。
        assertThrows(UnsupportedOperationException.class, () -> levels.put(20L, 999));
    }

    /** 复用防环规则，自己和任意深度子孙都不能成为新父节点。 */
    @ParameterizedTest
    @ValueSource(longs = {20L, 30L, 35L})
    void rejectsSelfOrDescendantAsParent(long newParentId) {
        // Arrange：保留原快照，确认拒绝操作没有留下部分修改。
        Map<Long, Category> nodes = categoryNodes();
        Map<Long, List<Object>> before = snapshot(nodes);

        // Act + Assert：精确检查业务码，而不仅是“抛过异常”。
        assertRejected(20L, newParentId, nodes, ErrorCode.CATEGORY_CYCLE);
        assertEquals(before, snapshot(nodes));
    }

    /** 无论是目标还是新父缺失，都明确返回类目不存在。 */
    @ParameterizedTest
    @CsvSource({"999, 10", "20, 999"})
    void rejectsMissingTargetOrParent(long categoryId, long newParentId) {
        // Arrange + Act + Assert：同一规则用参数化测试覆盖两种缺失位置。
        assertRejected(categoryId, newParentId, categoryNodes(), ErrorCode.CATEGORY_NOT_FOUND);
    }

    /** 新父禁用时，即使结构合法也拒绝移动。 */
    @Test
    void rejectsDisabledNewParent() {
        // Arrange：40 是另一个分支的合法根节点，但已禁用。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(40L).setStatus(CommonStatus.DISABLED);

        // Act + Assert：状态限制复用已有 assertEnabled 规则。
        assertRejected(20L, 40L, nodes, ErrorCode.FORBIDDEN);
    }

    /** 新父链原本就有环时，必须快速拒绝而不是一直向上遍历。 */
    @Test
    void rejectsExistingCycleInNewParentChain() {
        // Arrange：40 和 50 互相指向，目标 20 不属于这条父链。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(40L).setParentId(50L);

        // Act + Assert：检测已有环。
        assertRejected(20L, 50L, nodes, ErrorCode.CATEGORY_CYCLE);
    }

    /** 即使移到顶级不检查新父链，原子树的环也不能导致死循环。 */
    @Test
    void rejectsExistingCycleInMovedSubtree() {
        // Arrange：20 → 30 → 35 → 20 形成原子树中的环。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(20L).setParentId(35L);
        Map<Long, List<Object>> before = snapshot(nodes);

        // Act + Assert：失败时仍不修改任何输入对象。
        assertRejected(20L, 0L, nodes, ErrorCode.CATEGORY_CYCLE);
        assertEquals(before, snapshot(nodes));
    }

    /** 请求中未传父编号的语义由应用层处理，领域计算不接受缺失参数。 */
    @Test
    void rejectsNullArguments() {
        // Arrange：准备合法快照，分别只缺失一个必要参数。
        Map<Long, Category> nodes = categoryNodes();

        // Act + Assert：统一转为参数错误，避免泄露空指针异常。
        assertRejected(null, 0L, nodes, ErrorCode.PARAM_ERROR);
        assertRejected(20L, null, nodes, ErrorCode.PARAM_ERROR);
        assertRejected(20L, 0L, null, ErrorCode.PARAM_ERROR);
    }

    /** 真实类目编号必须为正数，只有新父编号允许使用 0。 */
    @ParameterizedTest
    @CsvSource({"0, 10", "-1, 10", "20, -1"})
    void rejectsInvalidIds(long categoryId, long newParentId) {
        // Arrange + Act + Assert：边界条件统一检查。
        assertRejected(categoryId, newParentId, categoryNodes(), ErrorCode.PARAM_ERROR);
    }

    /** 原层级为空或非正数时不能参与层级运算。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void rejectsInvalidOriginalLevel(Integer level) {
        // Arrange：目标存在，但原层级非法。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(20L).setLevel(level);

        // Act + Assert：不把坏数据转换成貌似合法的新层级。
        assertRejected(20L, 0L, nodes, ErrorCode.PARAM_ERROR);
    }

    /** 父层级加一和子孙层级加差值，都不能发生 int 溢出。 */
    @Test
    void rejectsLevelOverflowWithoutChangingSource() {
        // Arrange：新父层级已到 int 上限。
        Map<Long, Category> nodes = categoryNodes();
        nodes.get(40L).setLevel(Integer.MAX_VALUE);
        assertRejected(20L, 40L, nodes, ErrorCode.PARAM_ERROR);

        // Arrange：新父正常，但某个子孙加差值后溢出。
        nodes.get(40L).setLevel(1);
        nodes.get(35L).setLevel(Integer.MAX_VALUE);
        Map<Long, List<Object>> before = snapshot(nodes);

        // Act + Assert：本地可能已算出部分结果，但不会污染传入对象。
        assertRejected(20L, 50L, nodes, ErrorCode.PARAM_ERROR);
        assertEquals(before, snapshot(nodes));
    }

    /** 统一断言精确业务码，减少各异常场景的重复样板。 */
    private void assertRejected(Long id, Long parentId, Map<Long, Category> nodes, ErrorCode expected) {
        BizException exception = assertThrows(BizException.class,
                () -> CategoryDomainService.calculateLevelsAfterMove(id, parentId, nodes));
        assertEquals(expected.getCode(), exception.getCode());
    }

    /** 两个根分支；20 下含两代子孙，60 是不应随动的兄弟。 */
    private Map<Long, Category> categoryNodes() {
        return new HashMap<>(Map.of(
                10L, node(10L, 0L, 1),
                20L, node(20L, 10L, 2),
                30L, node(30L, 20L, 3),
                35L, node(35L, 30L, 4),
                40L, node(40L, 0L, 1),
                50L, node(50L, 40L, 2),
                60L, node(60L, 10L, 2)));
    }

    /** 创建纯内存节点，编号显式指定，不依赖数据库。 */
    private Category node(Long id, Long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setName("类目" + id);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        category.setCreatedAt(1000L);
        category.setUpdatedAt(2000L);
        category.setVersion(0);
        return category;
    }

    /** 保存所有实体字段的值，避免前后都引用同一对象而误判“没有修改”。 */
    private Map<Long, List<Object>> snapshot(Map<Long, Category> nodes) {
        return nodes.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> {
                    Category node = entry.getValue();
                    return List.of(node.getId(), node.getParentId(), node.getLevel(), node.getName(),
                            node.getSort(), node.getStatus(), node.getCreatedAt(), node.getUpdatedAt(),
                            node.getVersion());
                }));
    }
}
