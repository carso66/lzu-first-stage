package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductConverter;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.enums.user.UserTypeEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * <p> @description 商品写操作门面：跨服务卖家校验、跨聚合必填属性装配、发布/上下架状态流转在这里编排；
 * <p> 校验规则本身仍在 ProductDomainService，本类只负责取数与事务边界。
 * <p> 发布权限依据登录上下文中的身份类型 {@link UserTypeEnum} 判定。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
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

    /**
     * 发布商品：SELLER 身份（4301）-> 卖家启用（4301）-> 类目启用（4001）-> 必填属性（4004）-> SKU/价格/库存（4103/4402/4403）-> 落库 DRAFT。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProductResponse create(ProductCreateRequest request) {
        LoginUser loginUser = currentLoginUser();
        if (loginUser.getRole() != UserTypeEnum.SELLER) {
            throw new BizException(ProductServiceErrorCode.SELLER_UNAVAILABLE);
        }
        userAbility.verifySellerEnabled(loginUser.getIdentityId());
        Product product = ProductConverter.INSTANCE.toDomain(request);
        Category category = categoryDomainFacade.getById(request.getCategoryId(), true);
        ProductDomainService.validatePublish(product, category, requiredAttributeNames(category));
        Product saved = productDomainFacade.create(product);
        return ProductConverter.INSTANCE.toResponse(saved);
    }

    /**
     * 上架：复检类目、必填属性与「至少 1 个启用 SKU」，通过后单字段置为 ON。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onShelf(ProductIdRequest request) {
        Product product = productDomainFacade.getById(request.getId());
        Category category = categoryDomainFacade.getById(product.getCategoryId(), true);
        ProductDomainService.validateOnShelf(product, category, requiredAttributeNames(category));
        productDomainFacade.updateStatus(product.getId(), ProductStatusEnum.ON.getCode());
    }

    /**
     * 下架：仅改状态，不影响历史订单。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offShelf(ProductIdRequest request) {
        Product product = productDomainFacade.getById(request.getId());
        productDomainFacade.updateStatus(product.getId(), ProductStatusEnum.OFF.getCode());
    }

    /**
     * 内部扣库存：条件更新由领域门面/仓储保证原子性，影响行数为 0 时已区分 4201 / 4202。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deductStock(StockDeductRequest request) {
        productDomainFacade.deductStock(request.getSkuId(), request.getQuantity());
        return Boolean.TRUE;
    }

    /**
     * 当前登录上下文（Token 解析后写入 ThreadLocal）；缺失按 401 拒绝。
     */
    private LoginUser currentLoginUser() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || loginUser.getIdentityId() == null) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    /**
     * 跨聚合装配：类目下 required=true 的属性 id -> 属性池名称，供领域服务做必填校验。
     */
    private List<String> requiredAttributeNames(Category category) {
        if (category == null || category.getAttributes() == null || category.getAttributes().isEmpty()) {
            return List.of();
        }
        List<Long> requiredIds = category.getAttributes().stream()
                .filter(attribute -> Boolean.TRUE.equals(attribute.getRequired()))
                .map(CategoryAttribute::getAttributeId)
                .filter(Objects::nonNull)
                .toList();
        if (requiredIds.isEmpty()) {
            return List.of();
        }
        return attributeTemplateDomainFacade.findByIds(requiredIds).stream()
                .map(AttributeTemplate::getName)
                .filter(Objects::nonNull)
                .toList();
    }
}
