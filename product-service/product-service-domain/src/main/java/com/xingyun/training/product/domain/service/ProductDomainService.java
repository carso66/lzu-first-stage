package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** 商品发布和上架使用的领域规则。 */
public final class ProductDomainService {
    private ProductDomainService() {
    }

    /** 发布为草稿前，检查类目、已填写属性和每一条规格。 */
    public static void checkPublish(Product product, Category category, List<AttributeTemplate> templates) {
        checkAttributes(product, category, templates);
        if (product.getSkus() == null || product.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品至少需要一个规格");
        }
        product.getSkus().forEach(ProductDomainService::checkSku);
    }

    /** 上架时使用最新模板复查，并要求至少有一条启用的规格。 */
    public static void checkOnShelf(Product product, Category category, List<AttributeTemplate> templates) {
        checkAttributes(product, category, templates);
        if (product.getSkus() == null || product.getSkus().stream().noneMatch(ProductDomainService::isEnabled)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品至少需要一个启用的规格才能上架");
        }
    }

    /** 检查规格自身的启用状态，库存是否足够由实际扣减判断。 */
    public static boolean isEnabled(Sku sku) {
        return sku != null && Objects.equals(sku.getStatus(), CommonStatus.ENABLED.getCode());
    }

    private static void checkSku(Sku sku) {
        if (sku == null || sku.getSpec() == null || sku.getSpec().isBlank()
                || sku.getPrice() == null || sku.getStock() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "规格、价格和库存不能为空");
        }
        CommonStatus.from(sku.getStatus());
    }

    private static void checkAttributes(Product product, Category category, List<AttributeTemplate> templates) {
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品所属类目必须启用");
        }
        Map<String, String> values = product.getAttributes() == null ? Map.of() : product.getAttributes();
        Map<String, AttributeTemplate> byName = templates.stream()
                .collect(Collectors.toMap(AttributeTemplate::getName, template -> template));
        for (AttributeTemplate template : templates) {
            String value = values.get(template.getName());
            if (Boolean.TRUE.equals(template.getRequired()) && (value == null || value.isBlank())) {
                throw new BizException(ErrorCode.ATTRIBUTE_REQUIRED, "缺少必填属性：" + template.getName());
            }
        }
        values.forEach((name, value) -> checkValue(byName.get(name), value));
    }

    private static void checkValue(AttributeTemplate template, String value) {
        if (template == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "填写了不属于该类目的属性");
        }
        List<String> options = template.getOptions();
        if (value != null && !value.isBlank() && options != null && !options.isEmpty() && !options.contains(value)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "属性值不在选项中：" + template.getName());
        }
    }
}
