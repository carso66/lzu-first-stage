package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.SkuRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.domain.service.ProductDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 商品写事务执行器：由 ProductCmdFacadeImpl 在卖家远程校验通过后经 Spring 代理调用，确保本地事务边界不包裹跨服务 RPC。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class ProductWriteTxService {

    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    private final ProductDomainFacade productDomainFacade;

    /** 在本地写事务内校验类目、必填属性和规格并持久化草稿商品。 */
    @Transactional(rollbackFor = Exception.class)
    public ProductResponse createProduct(ProductCreateRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank()
                || request.getCategoryId() == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Category category = categoryDomainFacade.getById(request.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.list(request.getCategoryId());

        List<Sku> skus = buildSkus(request.getSkus());
        Product product = new Product();
        product.setName(request.getName().trim());
        product.setCategoryId(request.getCategoryId());
        product.setStatus(ProductStatusEnum.DRAFT);
        product.setAttributes(request.getAttributes());
        product.setSkus(skus);

        ProductDomainService.validateForPublish(product, category, templates);
        Product saved = productDomainFacade.create(product);
        return ProductConverter.INSTANCE.toResponse(saved);
    }

    /** 在本地写事务内按当前类目、模板和规格复检后上架商品。 */
    @Transactional(rollbackFor = Exception.class)
    public void onShelf(Long id) {
        Product product = productDomainFacade.getById(id);
        Category category = categoryDomainFacade.getById(product.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.list(product.getCategoryId());
        ProductDomainService.validateForOnShelf(product, category, templates);
        productDomainFacade.updateStatus(id, ProductStatusEnum.ON);
    }

    /** 在本地写事务内校验商品存在后下架商品。 */
    @Transactional(rollbackFor = Exception.class)
    public void offShelf(Long id) {
        productDomainFacade.getById(id);
        productDomainFacade.updateStatus(id, ProductStatusEnum.OFF);
    }

    private List<Sku> buildSkus(List<SkuRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        List<Sku> skus = new ArrayList<>(requests.size());
        for (SkuRequest item : requests) {
            if (item == null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            Sku sku = new Sku();
            sku.setSpec(item.getSpec());
            sku.setPrice(Price.of(item.getPrice()));
            sku.setStock(Stock.of(item.getStock()));
            sku.setStatus(CommonStatusEnum.ENABLED);
            skus.add(sku);
        }
        return skus;
    }
}
