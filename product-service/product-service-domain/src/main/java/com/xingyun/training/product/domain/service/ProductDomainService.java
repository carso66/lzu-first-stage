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
 * 商品发布的纯领域规则；只接收已加载对象，不读取上下文、数据库或远程服务。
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
        if (spec != null && spec.length() > ProductConstants.MAX_SPEC_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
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
