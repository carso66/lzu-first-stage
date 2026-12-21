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

/** 商品领域规则。调用方提供商品所属类目及该类目的最新模板。 */
public final class ProductDomainService {

    private ProductDomainService() {
    }

    /** 商品属性以模板名称为键，必填项不能缺失或只有空白。 */
    public static void validateRequiredAttributes(List<AttributeTemplate> templates,
                                                  Map<String, String> attributes) {
        for (AttributeTemplate template : templates) {
            if (!Boolean.TRUE.equals(template.getRequired())) {
                continue;
            }
            String name = template.getName();
            String value = attributes == null ? null : attributes.get(name);
            if (value == null || value.isBlank()) {
                throw new BizException(ErrorCode.ATTRIBUTE_REQUIRED, "缺少必填属性：" + name);
            }
        }
    }

    /** Price 和 Stock 的工厂方法已保证价格为正整数分、库存非负。 */
    public static void validateSkus(List<Sku> skus) {
        if (skus == null || skus.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "至少需要一个 SKU");
        }
        for (Sku sku : skus) {
            if (sku == null || sku.getPrice() == null || sku.getStock() == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "SKU、价格和库存不能为空");
            }
            Integer status = sku.getStatus();
            if (status != null && status != CommonStatus.ENABLED.getCode()
                    && status != CommonStatus.DISABLED.getCode()) {
                throw new BizException(ErrorCode.PARAM_ERROR, "SKU 状态不合法");
            }
        }
    }

    /** 新建 SKU 没有传状态时，保存时默认启用。 */
    public static void validateForPublish(Product product, Category category,
                                          List<AttributeTemplate> templates) {
        validateProduct(product, category, templates);
        for (Sku sku : product.getSkus()) {
            if (sku.getStatus() == null || isEnabled(sku)) {
                return;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR, "发布商品至少需要一个有效 SKU");
    }

    /** 复检时以实际启用状态为准，库存为 0 也允许上架。 */
    public static void validateForOnShelf(Product product, Category category,
                                          List<AttributeTemplate> templates) {
        validateProduct(product, category, templates);
        for (Sku sku : product.getSkus()) {
            if (isEnabled(sku)) {
                return;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR, "没有可上架的 SKU");
    }

    private static boolean isEnabled(Sku sku) {
        return sku.getStatus() != null && sku.getStatus() == CommonStatus.ENABLED.getCode();
    }

    private static void validateProduct(Product product, Category category,
                                        List<AttributeTemplate> templates) {
        if (product == null || product.getCategoryId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品和所属类目不能为空");
        }
        CategoryDomainService.assertEnabled(category);
        if (!product.getCategoryId().equals(category.getId())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "商品所属类目不匹配");
        }
        validateRequiredAttributes(templates, product.getAttributes());
        validateSkus(product.getSkus());
    }

    /** 只有商品所属卖家可以上下架，缺失归属的旧数据需先核实。 */
    public static void assertOwner(Product product, Long sellerId) {
        if (sellerId == null || !sellerId.equals(product.getSellerId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作该商品");
        }
    }

    /** 每次扣减的数量至少为 1。 */
    public static void validateDeductQuantity(Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "扣减数量至少为 1");
        }
    }
}
