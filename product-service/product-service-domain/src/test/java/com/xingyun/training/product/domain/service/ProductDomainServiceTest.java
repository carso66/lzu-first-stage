package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 商品发布纯领域测试：没有 Spring、数据库、Feign 或登录上下文。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductDomainServiceTest {
    /** 真实卖家编号不等于账号编号，防止不经意将账号写成归属。 */
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);

    /** 发布只生成 DRAFT，保留全部 SKU，不产生伪造的持久化元数据。 */
    @Test
    void createsDraftWithRealSellerAndAllSkus() {
        // Arrange：启用与禁用混合，零价零库存也合法。
        Sku enabled = ProductDomainService.createSku(null, 0L, 0, null);
        Sku disabled = ProductDomainService.createSku(" 蓝色/M ", Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        Category category = category();
        AttributeTemplate required = template(30L, "面料", true);
        Map<String, String> attributes = Map.of("面料", " 棉 ", "额外属性", "任意值");

        // Act：只校验当前直接类目的模板，不读父类目或远程身份。
        Product product = ProductDomainService.create("  纯棉T恤  ", category, SELLER,
                attributes, List.of(enabled, disabled), List.of(required));

        // Assert：状态、归属、精确金额和所有规格字段都正确。
        assertAll(
                () -> assertEquals("纯棉T恤", product.getName()),
                () -> assertEquals(30L, product.getCategoryId()),
                () -> assertEquals(200L, product.getSellerId()),
                () -> assertEquals(ProductStatus.DRAFT, product.getStatus()),
                () -> assertEquals(attributes, product.getAttributes()),
                () -> assertEquals(2, product.getSkus().size()),
                () -> assertEquals(CommonStatus.ENABLED, product.getSkus().get(0).getStatus()),
                () -> assertEquals(0L, product.getSkus().get(0).getPrice().getValue()),
                () -> assertEquals(0, product.getSkus().get(0).getStock().getValue()),
                () -> assertEquals(CommonStatus.DISABLED, product.getSkus().get(1).getStatus()),
                () -> assertEquals(" 蓝色/M ", product.getSkus().get(1).getSpec()),
                () -> assertEquals(Long.MAX_VALUE, product.getSkus().get(1).getPrice().getValue()),
                () -> assertEquals(Integer.MAX_VALUE, product.getSkus().get(1).getStock().getValue()),
                () -> assertNull(product.getId()),
                () -> assertNull(product.getCreatedAt()),
                () -> assertNull(product.getUpdatedAt()),
                () -> assertNull(product.getVersion()),
                () -> assertNull(product.getSkus().get(0).getProductId()),
                () -> assertNull(product.getSkus().get(0).getId())
        );
    }

    /** 长度以去首尾空格后的名称为准。 */
    @Test
    void acceptsNameAtLengthBoundary() {
        // Arrange
        String name = "名".repeat(128);
        // Act
        Product product = create(" " + name + " ", Map.of(), List.of(sku()), List.of());
        // Assert
        assertEquals(name, product.getName());
    }

    /** null、空串和纯空白合并参数化测试，避免重复测试结构。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n", "　"})
    void rejectsMissingName(String name) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> create(name, Map.of(), List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 超长名称不能靠截断变成合法名称。 */
    @Test
    void rejectsTooLongName() {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> create("名".repeat(129), Map.of(), List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 直接类目不存在时沿用类目业务码。 */
    @Test
    void rejectsMissingCategory() {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.create("商品", null, SELLER, null, List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), exception.getCode());
    }

    /** 类目编号必须明确且为正，不把零解释为商品的合法所属类目。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidCategoryId(Long id) {
        // Arrange
        Category category = category();
        category.setId(id);
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.create("商品", category, SELLER, null, List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 不明确启用的类目不允许发布。 */
    @ParameterizedTest
    @NullSource
    @EnumSource(value = CommonStatus.class, names = "DISABLED")
    void rejectsCategoryNotEnabled(CommonStatus status) {
        // Arrange：同时验证缺失状态和明确禁用。
        Category category = category();
        category.setStatus(status);
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.create("商品", category, SELLER, null, List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }

    /** 没有身份结果不能默认使用账号编号或某个测试卖家。 */
    @Test
    void rejectsMissingSellerIdentity() {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.create("商品", category(), null, null, List.of(sku()), List.of()));
        // Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }

    /** 不存在、null、空串和空白的必填属性均精确报 4004。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "　"})
    void rejectsEmptyRequiredAttribute(String value) {
        // Arrange：HashMap 保留显式 null，不能用 Map.of 构造该场景。
        Map<String, String> attributes = new HashMap<>();
        attributes.put("面料", value);
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> create("商品", attributes, List.of(sku()), List.of(template(30L, "面料", true))));
        // Assert
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(), exception.getCode());
    }

    /** null 或空属性映射都不能绕过必填检查。 */
    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingRequiredAttribute(Map<String, String> attributes) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> create("商品", attributes, List.of(sku()), List.of(template(30L, "面料", true))));
        // Assert
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(), exception.getCode());
    }

    /** 有多个必填项时必须全部满足，不能只检查第一项。 */
    @Test
    void checksEveryRequiredTemplateByExactName() {
        // Arrange：同义或带空格的键不自动改写成模板名称。
        List<AttributeTemplate> templates = List.of(template(30L, "面料", true), template(30L, "产地", true));
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> create("商品", Map.of("面料", "棉", " 产地 ", "兰州"), List.of(sku()), templates));
        // Assert
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(), exception.getCode());
    }

    /** 无直接模板时无必填项；不沿 parentId 加载祖先模板。 */
    @Test
    void acceptsNoDirectTemplatesAndNoAttributes() {
        // Arrange / Act：category() 的 parentId=20，但没有查询祖先的能力或入参。
        Product product = create("商品", null, List.of(sku()), List.of());
        // Assert
        assertTrue(product.getAttributes().isEmpty());
        assertEquals(30L, product.getCategoryId());
    }

    /** 只检查必填，不扩充 options、规格维度、未定义属性或选填值限制。 */
    @Test
    void doesNotAddOptionalValueOrSpecCombinationRules() {
        // Arrange
        AttributeTemplate required = template(30L, "颜色", true);
        required.setOptions(List.of("红色"));
        required.setSkuDimension(true);
        Map<String, String> attributes = new HashMap<>();
        attributes.put("颜色", "蓝色");
        attributes.put("选填", null);
        attributes.put("额外", "");
        // Act：不在 options 中的值也合法，spec 不匹配也不解析。
        Product product = create("商品", attributes, List.of(sku()),
                List.of(required, template(30L, "选填", false)));
        // Assert
        assertEquals(attributes, product.getAttributes());
        assertNull(product.getSkus().get(0).getSpec());
    }

    /** 模板加载/组装错误是内部异常，不能假装没有必填规则而放行。 */
    @ParameterizedTest
    @MethodSource("invalidTemplateLists")
    void rejectsBrokenTemplateAssembly(List<AttributeTemplate> templates) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> create("商品", Map.of(), List.of(sku()), templates));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    private static Stream<Arguments> invalidTemplateLists() {
        return Stream.of(
                Arguments.of((Object) null),
                Arguments.of(Arrays.asList((AttributeTemplate) null)),
                Arguments.of(List.of(template(20L, "父类目模板", true))),
                Arguments.of(List.of(template(30L, null, true))),
                Arguments.of(List.of(template(30L, " ", false)))
        );
    }

    /** SKU 状态严格解释，null 默认启用，不影响全局旧枚举转换。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 1})
    void parsesOnlySupportedSkuStatuses(Integer status) {
        // Arrange / Act
        Sku sku = ProductDomainService.createSku(null, 1L, 1, status);
        // Assert
        assertEquals(status != null && status == 0 ? CommonStatus.DISABLED : CommonStatus.ENABLED,
                sku.getStatus());
        assertNull(sku.getProductId());
        assertNull(sku.getId());
    }

    /** 未知状态不能被回落为禁用。 */
    @ParameterizedTest
    @ValueSource(ints = {-1, 2, Integer.MAX_VALUE})
    void rejectsUnknownSkuStatus(Integer status) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.createSku(null, 1L, 1, status));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 无论 SKU 是否启用，金额或库存缺失/负数均不能提交。 */
    @ParameterizedTest
    @MethodSource("invalidSkuNumbers")
    void rejectsInvalidNumbersEvenForDisabledSku(Long price, Integer stock, Integer status) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.createSku(null, price, stock, status));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private static Stream<Arguments> invalidSkuNumbers() {
        return Stream.of(0, 1).flatMap(status -> Stream.of(
                Arguments.of(null, 1, status), Arguments.of(-1L, 1, status),
                Arguments.of(1L, null, status), Arguments.of(1L, -1, status)));
    }

    /** 不额外限制可选规格为空，128 字符边界合法。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void keepsOptionalSpecUnchanged(String spec) {
        // Arrange / Act
        Sku sku = ProductDomainService.createSku(spec, 1L, 1, 1);
        // Assert
        assertEquals(spec, sku.getSpec());
    }

    /** 规格长度边界与方案一致，不截断超长描述。 */
    @Test
    void enforcesSpecLengthBoundary() {
        // Arrange
        String spec = "规".repeat(128);
        // Act
        Sku sku = ProductDomainService.createSku(spec, 1L, 1, 1);
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.createSku(spec + "格", 1L, 1, 1));
        // Assert
        assertEquals(spec, sku.getSpec());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 空集合、null 元素、全禁用以及绕过工厂设置的坏规格都必须拒绝。 */
    @ParameterizedTest
    @MethodSource("invalidSkuLists")
    void rejectsInvalidSkuCollection(List<Sku> skus) {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> create("商品", Map.of(), skus, List.of()));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private static Stream<Arguments> invalidSkuLists() {
        Sku noPrice = sku();
        noPrice.setPrice(null);
        noPrice.setStatus(CommonStatus.DISABLED);
        Sku noStock = sku();
        noStock.setStock(null);
        noStock.setStatus(CommonStatus.DISABLED);
        Sku longSpec = sku();
        longSpec.setSpec("x".repeat(129));
        longSpec.setStatus(CommonStatus.DISABLED);
        return Stream.of(
                Arguments.of((Object) null), Arguments.of(List.of()),
                Arguments.of(Arrays.asList(sku(), null)),
                Arguments.of(List.of(ProductDomainService.createSku(null, 0L, 0, 0))),
                Arguments.of(List.of(sku(), noPrice)), Arguments.of(List.of(sku(), noStock)),
                Arguments.of(List.of(sku(), longSpec))
        );
    }

    /** 复制的不只是列表，原 SKU 的可变 setter 也不能改变已创建聚合。 */
    @Test
    void copiesMutableInputsAndDropsExternalPersistenceMetadata() {
        // Arrange
        Map<String, String> attributes = new HashMap<>(Map.of("面料", "棉"));
        Sku source = sku();
        source.setId(999L);
        source.setProductId(888L);
        source.setCreatedAt(1000L);
        source.setUpdatedAt(2000L);
        source.setVersion(3);
        source.setStatus(null);
        List<Sku> skus = new ArrayList<>(List.of(source));
        Product product = create("商品", attributes, skus, List.of());

        // Act：调用方更改输入对象和容器。
        attributes.put("面料", "麻");
        skus.clear();
        source.setSpec("改动");
        source.setStatus(CommonStatus.DISABLED);

        // Assert：聚合保持快照，输入元数据仍在原对象但不会进入新实体。
        Sku snapshot = product.getSkus().get(0);
        assertNotSame(source, snapshot);
        assertEquals("棉", product.getAttributes().get("面料"));
        assertEquals(1, product.getSkus().size());
        assertNull(snapshot.getSpec());
        assertEquals(CommonStatus.ENABLED, snapshot.getStatus());
        assertNull(snapshot.getId());
        assertNull(snapshot.getProductId());
        assertNull(snapshot.getCreatedAt());
        assertNull(snapshot.getUpdatedAt());
        assertNull(snapshot.getVersion());
        assertEquals(999L, source.getId());
        assertEquals(888L, source.getProductId());
    }

    /** 失败不改输入对象；规则没有部分保存或部分修复。 */
    @Test
    void leavesInputsUnchangedWhenCreationFails() {
        // Arrange
        Category category = category();
        Sku disabled = ProductDomainService.createSku("原规格", 1L, 1, 0);
        List<Sku> skus = new ArrayList<>(List.of(disabled));
        Map<String, String> attributes = new HashMap<>(Map.of("属性", "原值"));
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductDomainService.create(" 商品 ", category, SELLER, attributes, skus, List.of()));
        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
        assertEquals(Map.of("属性", "原值"), attributes);
        assertEquals(List.of(disabled), skus);
        assertEquals(CommonStatus.DISABLED, disabled.getStatus());
        assertEquals("原规格", disabled.getSpec());
        assertNull(disabled.getProductId());
    }

    private Product create(String name, Map<String, String> attributes, List<Sku> skus,
                           List<AttributeTemplate> templates) {
        return ProductDomainService.create(name, category(), SELLER, attributes, skus, templates);
    }

    private static Category category() {
        Category category = new Category();
        category.setId(30L);
        category.setParentId(20L);
        category.setLevel(3);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    private static AttributeTemplate template(Long categoryId, String name, boolean required) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setRequired(required);
        return template;
    }

    private static Sku sku() {
        return ProductDomainService.createSku(null, 9900L, 1, 1);
    }
}
