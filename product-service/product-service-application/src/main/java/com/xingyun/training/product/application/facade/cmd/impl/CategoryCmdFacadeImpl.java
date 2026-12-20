package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * 新增类目用例：解析父节点、构造对象、查重保存并转换响应
 */
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    /** 通过领域门面使用类目查询和保存能力 */
    private final CategoryDomainFacade categoryDomainFacade;

    /** 应用层权限检查，领域服务不读取登录上下文。 */
    private final LoginAccessChecker loginAccessChecker;

    /** 通过构造方法注入领域门面和权限检查组件 */
    public CategoryCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade,
                                 LoginAccessChecker loginAccessChecker) {
        this.categoryDomainFacade = categoryDomainFacade;
        this.loginAccessChecker = loginAccessChecker;
    }

    /** 在同一个本地事务中执行用例。 */
    @Override
    @Transactional
    public CategoryResponse create(CategoryCreateRequest request) {

        // 先确认写权限，再处理请求和读取仓储；有效买家 Token 不具备写权限。
        loginAccessChecker.requireSeller();

        // 拒绝空请求，避免后续读取字段时发生空指针异常
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 当前方案规定新增默认启用，拒绝其他创建状态
        if (request.getStatus() != null
                && request.getStatus() != CommonStatus.ENABLED.getCode()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 未指定父编号时，按创建顶级类目处理
        Long parentId = request.getParentId();
        if (parentId == null) {
            parentId = CategoryConstants.ROOT_PARENT_ID;
        }

        // 父编号不能为负数
        if (parentId < CategoryConstants.ROOT_PARENT_ID) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 顶级类目没有父对象，非顶级必须查到真实父类目
        Category parent = null;
        if (!parentId.equals(CategoryConstants.ROOT_PARENT_ID)) {
            parent = categoryDomainFacade.getById(parentId);
        }

        // 复用已有规则，校验名称、父状态，并设置层级与默认值
        Category category = CategoryDomainService.create(
                request.getName(), parent, request.getSort()
        );

        // 查重并保存，得到已经回填编号的类目
        Category saved = categoryDomainFacade.create(category);

        // 不向外暴露领域对象，转换成接口响应
        return CategoryConverter.INSTANCE.toResponse(saved);
    }
}
