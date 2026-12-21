package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.ProductConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 商品发布、归属、上下架及SKU可售性的纯领域规则；只接收已加载对象，不读取上下文、数据库或远程服务。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
public final class ProductDomainService {
    private ProductDomainService() {
    }

    /**
     * 构造未持久化的 SKU。未传状态默认启用；禁用规格也必须有合法价格和库存。
     *
     * @param spec 可选描述，提供时最多 128 字符，不额外去空格或解析组合
     * @param price 非空非负整数分
     * @param stock 非空非负数量
     * @param status null、1 为启用，0 为禁用，其他值拒绝
     * @return 不含编号、所属商品编号和持久化元数据的规格
     */
    public static Sku createSku(String spec, Long price, Integer stock, Integer status) {
        assertSpec(spec);
        CommonStatus skuStatus = parseSkuStatus(status);
        Sku sku = new Sku();
        sku.setSpec(spec);
        sku.setPrice(Price.of(price));
        sku.setStock(Stock.of(stock));
        sku.setStatus(skuStatus);
        return sku;
    }

    /**
     * 校验后创建 DRAFT 商品，不会保存或修改任何输入对象。
     *
     * @param name 商品名称，去首尾空格后为 1～128 字符
     * @param category 已加载的直接类目，必须存在且启用
     * @param seller 已由 UserAbility 验证的有效卖家身份；本方法不代替远程校验
     * @param attributes 商品属性；null 按空映射处理，不过滤额外或选填属性
     * @param skus 全部待创建规格，每个都须合法，且至少一个启用
     * @param templates 仅直接类目的模板，空列表表示没有模板，不能传 null
     * @return 未持久化商品，归属写入真实 sellerId，编号、时间和版本留给仓储
     */
    public static Product create(String name, Category category, SellerIdentity seller,
                                 Map<String, String> attributes, List<Sku> skus,
                                 List<AttributeTemplate> templates) {
        String normalizedName = normalizeName(name);
        assertCategoryAndSeller(category, seller);
        Map<String, String> attributeSnapshot =
                attributes == null ? new HashMap<>() : new HashMap<>(attributes);
        assertRequiredAttributes(category.getId(), attributeSnapshot, templates);
        List<Sku> skuSnapshots = copyAndValidateSkus(skus);

        Product product = new Product();
        product.setName(normalizedName);
        product.setCategoryId(category.getId());
        product.setSellerId(seller.getSellerId());
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(attributeSnapshot);
        product.setSkus(skuSnapshots);
        return product;
    }

    /**
     * 检查已持久化商品是否属于当前可信卖家；不把账号编号当成卖家编号。
     * 调用方必须先通过 UserAbility 获取本次有效身份，本方法不能代替实时资格检查。
     *
     * @param product 已加载的商品主表，null 表示商品不存在
     * @param seller 本次已验证账号和卖家均启用的身份
     */
    public static void assertOwnedBy(Product product, SellerIdentity seller) {
        if (seller == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        // 缺失持久化标识属于内部装配错误，不猜测归属，也不把坏对象当成合法草稿。
        if (product.getId() == null || product.getId() <= 0
                || product.getSellerId() == null || product.getSellerId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        if (!Objects.equals(product.getSellerId(), seller.getSellerId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 复检后上架，只在全部检查通过后修改商品状态，不修改其他字段或任何 SKU。
     * 已经 ON 也必须复检，失败保留原状态；成功但状态未变时无需再次写库。
     *
     * @param product 已加载全部 SKU 的已持久化商品
     * @param seller 本次实时验证的有效卖家，必须与商品真实归属一致
     * @param category 已加载的直接类目，必须存在且启用
     * @param templates 仅直接类目的模板，不继承父类目模板
     * @return 状态是否改变；false 表示复检成功且原来已上架，不表示失败
     */
    public static boolean onShelf(Product product, SellerIdentity seller, Category category,
                                  List<AttributeTemplate> templates) {
        assertOwnedBy(product, seller);
        assertKnownStatus(product);
        assertCategoryAndSeller(category, seller);
        if (!Objects.equals(product.getCategoryId(), category.getId())) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        Map<String, String> attributes = product.getAttributes() == null ? Map.of() : product.getAttributes();
        assertRequiredAttributes(category.getId(), attributes, templates);
        assertSaleSkus(product);
        return changeStatus(product, ProductStatus.ON);
    }

    /**
     * 本人下架，不要求类目仍启用、属性仍齐全或 SKU 仍可用；草稿也可直接下架。
     *
     * @param product 已持久化商品主表，下架无需加载类目、模板或 SKU
     * @param seller 本次实时验证的有效卖家；被禁用卖家不能通过本方法获得例外
     * @return 状态是否改变；原本 OFF 时成功返回 false，调用方应跳过更新
     */
    public static boolean offShelf(Product product, SellerIdentity seller) {
        assertOwnedBy(product, seller);
        assertKnownStatus(product);
        return changeStatus(product, ProductStatus.OFF);
    }

    /**
     * 判断当前快照是否至少可买一件；正常的草稿、下架、禁用或零库存返回false。
     * 只检查本商品与指定SKU，不加载类目、模板或其他规格，也不重新校验卖家资格。
     *
     * @param product SKU所属商品主表；缺失表示持久化关系异常，不能伪造上下架状态
     * @param sku 已加载的持久化SKU；null表示不存在，抛SKU_NOT_FOUND
     * @return 商品ON、SKU启用且库存大于零时为true；不保证指定数量足够或后续一定扣减成功
     */
    public static boolean isSkuSellable(Product product, Sku sku) {
        assertStoredSku(product, sku);
        return product.getStatus() == ProductStatus.ON
                && sku.getStatus() == CommonStatus.ENABLED
                && sku.getStock().getValue() > 0;
    }

    /**
     * 检查扣库存的数量、商品上架与SKU启用前置条件，不执行内存扣减。
     * 库存是否足够必须由后续数据库条件UPDATE决定；包括零库存也不能在此误报403。
     *
     * @param product 外层已在本次可写事务内锁定的所属商品；本方法不能验证或代替数据库锁
     * @param sku 已读取的目标SKU，不要求加载完整规格列表
     * @param quantity 非空正整数；允许Integer最大值，不自行设置额外上限
     */
    public static void assertStockDeductible(Product product, Sku sku, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        assertStoredSku(product, sku);
        if (product.getStatus() != ProductStatus.ON || sku.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        // 不用isSkuSellable作为扣减门槛：余量不足/竞争失败由条件更新零行映射4202。
    }

    /** 查询与扣减共用持久化快照检查；坏关系或缺失字段明确500，不默认为不可售。 */
    private static void assertStoredSku(Product product, Sku sku) {
        if (sku == null) {
            throw new BizException(ErrorCode.SKU_NOT_FOUND);
        }
        if (product == null || product.getId() == null || product.getId() <= 0
                || product.getStatus() == null
                || sku.getId() == null || sku.getId() <= 0
                || sku.getProductId() == null || sku.getProductId() <= 0
                || !Objects.equals(product.getId(), sku.getProductId())
                || sku.getStatus() == null || sku.getPrice() == null || sku.getStock() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    /** 读取的商品必须具有明确状态，不能通过一次操作悄悄修复坏存储快照。 */
    private static void assertKnownStatus(Product product) {
        if (product.getStatus() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    /** 已存规格不采用新建时的 null 状态默认值，也不丢弃禁用或不合法的成员。 */
    private static void assertSaleSkus(Product product) {
        List<Sku> skus = product.getSkus();
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        boolean hasEnabled = false;
        for (Sku sku : skus) {
            if (sku == null || sku.getPrice() == null || sku.getStock() == null || sku.getStatus() == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            if (!Objects.equals(product.getId(), sku.getProductId())) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            assertSpec(sku.getSpec());
            // Price/Stock 工厂已保证值非空非负；这里不重建规格，以免丢失原编号和元数据。
            hasEnabled |= sku.getStatus() == CommonStatus.ENABLED;
        }
        if (!hasEnabled) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    /** 最后一步才修改状态；时间、版本与真实更新结果由后续仓储负责。 */
    private static boolean changeStatus(Product product, ProductStatus target) {
        if (product.getStatus() == target) {
            return false;
        }
        product.setStatus(target);
        return true;
    }

    /** 新建与上架共用规格描述边界，不解析 spec 或额外校验可选值。 */
    private static void assertSpec(String spec) {
        if (spec != null && spec.length() > ProductConstants.MAX_SPEC_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    /** 不沿用 CommonStatus.from 的宽松回落，避免未知状态被悄悄解释为禁用。 */
    private static CommonStatus parseSkuStatus(Integer status) {
        if (status == null || status == CommonStatus.ENABLED.getCode()) {
            return CommonStatus.ENABLED;
        }
        if (status == CommonStatus.DISABLED.getCode()) {
            return CommonStatus.DISABLED;
        }
        throw new BizException(ErrorCode.PARAM_ERROR);
    }

    private static String normalizeName(String name) {
        if (name == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        String normalizedName = name.trim();
        if (normalizedName.isBlank() || normalizedName.length() > ProductConstants.MAX_NAME_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return normalizedName;
    }

    private static void assertCategoryAndSeller(Category category, SellerIdentity seller) {
        if (seller == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getId() == null || category.getId() <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /** 模板由外层按直接类目精确查询；装配出错明确失败，不静默漏检或继承祖先模板。 */
    private static void assertRequiredAttributes(Long categoryId, Map<String, String> attributes,
                                                 List<AttributeTemplate> templates) {
        if (templates == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        for (AttributeTemplate template : templates) {
            if (template == null || !Objects.equals(categoryId, template.getCategoryId())
                    || template.getName() == null || template.getName().isBlank()) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            String value = attributes.get(template.getName());
            if (Boolean.TRUE.equals(template.getRequired()) && (value == null || value.isBlank())) {
                throw new BizException(ErrorCode.ATTRIBUTE_REQUIRED);
            }
        }
    }

    /** 逐条重新校验并复制，防止绕过 createSku 的 setter 输入或外部引用修改聚合。 */
    private static List<Sku> copyAndValidateSkus(List<Sku> skus) {
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        List<Sku> snapshots = new ArrayList<>();
        boolean hasEnabled = false;
        for (Sku sku : skus) {
            if (sku == null || sku.getPrice() == null || sku.getStock() == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            // 新建规格只复制业务字段；不接受外部对象携带的 id、productId、时间或版本。
            Sku snapshot = createSku(sku.getSpec(), sku.getPrice().getValue(), sku.getStock().getValue(),
                    sku.getStatus() == null ? null : sku.getStatus().getCode());
            snapshots.add(snapshot);
            hasEnabled |= snapshot.getStatus() == CommonStatus.ENABLED;
        }
        if (!hasEnabled) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return snapshots;
    }
}
