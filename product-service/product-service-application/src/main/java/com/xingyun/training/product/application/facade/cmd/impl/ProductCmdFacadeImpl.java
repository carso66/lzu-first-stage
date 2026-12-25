package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.SellerRoleGuard;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品写门面实现。
 */
@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {

    private final ProductDomainFacade productDomainFacade;
    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    private final UserAbility userAbility;

    public ProductCmdFacadeImpl(ProductDomainFacade productDomainFacade,
                                CategoryDomainFacade categoryDomainFacade,
                                AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                UserAbility userAbility) {
        this.productDomainFacade = productDomainFacade;
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.userAbility = userAbility;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductResponse publish(ProductCreateRequest request) {
        // 1. 远程卖家校验（本地事务之前）
        userAbility.verifySellerEnabled();

        // 2. 类目 + 属性模板
        Category category = categoryDomainFacade.getById(request.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategoryId(request.getCategoryId());

        // 3. 组装商品（初始草稿，SKU 初始启用）
        Product product = new Product();
        product.setName(request.getName().trim());
        product.setCategoryId(request.getCategoryId());
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(request.getAttributes());
        product.setSkus(toSkus(request.getSkus()));

        // 4. 发布校验（纯规则，事务外）
        ProductDomainService.validatePublish(product, category, templates);

        Product saved = productDomainFacade.create(product);
        return ProductConverter.INSTANCE.toResponse(saved);
    }

    @Override
    public void onShelf(Long id) {
        SellerRoleGuard.assertSeller();
        Product product = productDomainFacade.getById(id);
        Category category = categoryDomainFacade.getById(product.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategoryId(product.getCategoryId());
        ProductDomainService.validateOnShelf(product, category, templates);
        productDomainFacade.updateStatus(id, ProductStatus.ON);
    }

    @Override
    public void offShelf(Long id) {
        SellerRoleGuard.assertSeller();
        productDomainFacade.updateStatus(id, ProductStatus.OFF);
    }

    private List<Sku> toSkus(List<SkuRequest> requests) {
        List<Sku> skus = new ArrayList<>();
        for (SkuRequest request : requests) {
            Sku sku = new Sku();
            sku.setSpec(request.getSpec());
            sku.setPrice(request.getPrice());
            sku.setStock(request.getStock());
            sku.setStatus(1);
            skus.add(sku);
        }
        return skus;
    }
}
