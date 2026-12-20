package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.AttributeTemplateConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 创建模板的跨聚合编排：权限 → 输入 → 类目 → 领域规则 → 查重保存 → 响应。 */
@Service
public class AttributeTemplateCmdFacadeImpl implements AttributeTemplateCmdFacade {
    private final CategoryDomainFacade categoryDomainFacade;
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;
    private final LoginAccessChecker loginAccessChecker;

    public AttributeTemplateCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                          AttributeTemplateDomainFacade attributeTemplateDomainFacade,
                                          LoginAccessChecker loginAccessChecker) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
        this.loginAccessChecker = loginAccessChecker;
    }

    /** 经 Spring 代理调用时统一管理本地事务，领域服务和仓储不自行创建独立事务。 */
    @Override
    @Transactional
    public AttributeTemplateResponse create(AttributeTemplateCreateRequest request) {
        // 权限先于参数和仓储；买家即使持有有效 Token，也不能维护模板。
        loginAccessChecker.requireSeller();
        if (request == null || request.getCategoryId() == null || request.getCategoryId() <= 0
                || request.getName() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        String name = request.getName().trim();
        if (name.isBlank() || name.length() > AttributeTemplateConstants.MAX_NAME_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 无效输入不先查库；领域服务仍独立守住不变量，不能依赖 HTTP 的 @Valid。
        // 这里只要求类目存在，不照搬创建子类目时的“父类目必须启用”。
        Category category = categoryDomainFacade.getById(request.getCategoryId());
        AttributeTemplate template = AttributeTemplateDomainService.create(category, name,
                request.getOptions(), request.getSkuDimension(), request.getRequired());
        AttributeTemplate saved = attributeTemplateDomainFacade.create(template);
        return AttributeTemplateConverter.INSTANCE.toResponse(saved);
    }
}
