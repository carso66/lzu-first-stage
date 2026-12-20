package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.ProductConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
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
 * 发布编排：角色 → 基础输入 → 远程有效卖家 → 类目/直接模板 → 领域规则 → 事务保存。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Service
public class ProductCmdFacadeImpl implements ProductCmdFacade {
    /** 类目是其他聚合，由 Cmd 加载，不在商品领域门面里互调。 */
    private final CategoryDomainFacade categoryDomainFacade;
    /** 只按直接类目查询模板，不自动继承。 */
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    /** 同一个商品聚合的组合持久化能力。 */
    private final ProductDomainFacade productDomainFacade;
    /** 先拒绝买家，避免输入错误掩盖权限错误。 */
    private final LoginAccessChecker loginAccessChecker;
    /** 每次查询真实有效卖家，不以角色通过代替实时资格。 */
    private final CurrentSellerResolver currentSellerResolver;

    /** 注入门面和身份组件，不直接访问 Mapper、PO、仓储实现或 Feign。 */
    public ProductCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                ProductDomainFacade productDomainFacade,
                                LoginAccessChecker loginAccessChecker,
                                CurrentSellerResolver currentSellerResolver) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.productDomainFacade = productDomainFacade;
        this.loginAccessChecker = loginAccessChecker;
        this.currentSellerResolver = currentSellerResolver;
    }

    /** 通过 Spring 代理调用时开启本地事务；任何 SKU 或响应转换失败都不能部分提交。 */
    @Override
    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        loginAccessChecker.requireSeller();
        List<Sku> skus = validateAndBuildSkus(request);
        SellerIdentity seller = currentSellerResolver.requireEffectiveSeller();
        Category category = categoryDomainFacade.getById(request.getCategoryId());
        List<AttributeTemplate> templates = attributeTemplateDomainFacade.listByCategoryId(request.getCategoryId());
        Product product = ProductDomainService.create(request.getName(), category, seller,
                request.getAttributes(), skus, templates);
        return ProductConverter.INSTANCE.toResponse(productDomainFacade.create(product));
    }

    /** 即使跳过 Bean Validation 本地调用，也先挡住非法输入，不先远程查人或读库。 */
    private List<Sku> validateAndBuildSkus(ProductCreateRequest request) {
        if (request == null || request.getName() == null || request.getCategoryId() == null
                || request.getCategoryId() <= 0 || request.getSkus() == null || request.getSkus().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        String name = request.getName().trim();
        if (name.isBlank() || name.length() > ProductConstants.MAX_NAME_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        List<Sku> skus = new ArrayList<>(request.getSkus().size());
        for (SkuRequest sku : request.getSkus()) {
            if (sku == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            skus.add(ProductDomainService.createSku(sku.getSpec(), sku.getPrice(), sku.getStock(), sku.getStatus()));
        }
        return skus;
    }
}
