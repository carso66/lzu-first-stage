package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.security.LoginAccessChecker;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


/**
 * 类目写用例：协调权限、领域规则、仓储和本地事务，再转换响应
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

    /** 全部校验和层级计划计算完成后，才在同一事务中更新目标及子孙。 */
    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        loginAccessChecker.requireSeller();
        if (id == null || id <= 0 || request == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        // 输入先收敛为局部变量，不使用 CommonStatus.from 的未知值默认禁用行为。
        Long requestedParentId = request.getParentId();
        String name = request.getName() == null ? null : request.getName().trim();
        Integer sort = request.getSort();
        CommonStatus status = checkedStatus(request.getStatus());
        if ((requestedParentId != null && requestedParentId < CategoryConstants.ROOT_PARENT_ID)
                || (name != null && (name.isBlank() || name.length() > CategoryConstants.MAX_NAME_LENGTH))) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        Category target = categoryDomainFacade.getById(id);
        Long finalParentId = requestedParentId == null ? target.getParentId() : requestedParentId;
        String finalName = name == null ? target.getName() : name;
        boolean moving = !Objects.equals(finalParentId, target.getParentId());
        Map<Long, Category> categories = new HashMap<>();
        Map<Long, Integer> levels = Map.of();
        if (moving) {
            // 一次加载平铺快照，防环和寻找子孙都在领域服务的内存索引上完成。
            for (Category category : categoryDomainFacade.findAll()) {
                categories.put(category.getId(), category);
            }
            levels = CategoryDomainService.calculateLevelsAfterMove(id, finalParentId, categories);
        } else if (requestedParentId != null
                && requestedParentId != CategoryConstants.ROOT_PARENT_ID) {
            // 即使显式传入原父编号，也按契约检查启用；省略父编号则不额外限制基础信息修改。
            CategoryDomainService.assertEnabled(categoryDomainFacade.getById(requestedParentId));
        }

        boolean basicChanged = !Objects.equals(finalName, target.getName())
                || (sort != null && !Objects.equals(sort, target.getSort()))
                || (status != null && status != target.getStatus());
        if (!moving && !basicChanged) {
            // 包括空对象和规范化后与原值一致的请求：已确认存在，不查重、不执行无效写入。
            return CategoryConverter.INSTANCE.toResponse(target);
        }

        // 使用最终名称和最终父编号，排除自己；失败时还没有执行任何 UPDATE。
        categoryDomainFacade.assertSiblingNameAvailable(finalParentId, finalName, id);
        Integer newLevel = moving ? levels.get(id) : null;
        categoryDomainFacade.update(id, category -> {
            // 只设置明确提供的基础字段，不用此前查询到的旧值覆盖省略字段。
            CategoryDomainService.updateBasicInfo(category, name, sort, status);
            if (moving) {
                category.setParentId(finalParentId);
                category.setLevel(newLevel);
            }
        });

        // 目标先写，子孙按编号稳定遍历；只改子孙层级，保留它们的父编号及其他信息。
        // 这里的写入会由仓储读取单节点进行 diff；不是在父链或找子孙时逐节点查库。
        Map<Long, Category> snapshot = categories;
        levels.entrySet().stream()
                .filter(entry -> !Objects.equals(entry.getKey(), id))
                .filter(entry -> !Objects.equals(snapshot.get(entry.getKey()).getLevel(), entry.getValue()))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> categoryDomainFacade.update(entry.getKey(),
                        category -> category.setLevel(entry.getValue())));

        // 再读目标，返回实际持久化结果；任何一步异常都会回滚本次全部节点更新。
        return CategoryConverter.INSTANCE.toResponse(categoryDomainFacade.getById(id));
    }

    /** null 保持原值，显式状态只允许已有枚举中的 0/1。 */
    private CommonStatus checkedStatus(Integer code) {
        if (code == null) {
            return null;
        }
        for (CommonStatus value : CommonStatus.values()) {
            if (code == value.getCode()) {
                return value;
            }
        }
        throw new BizException(ErrorCode.PARAM_ERROR);
    }
}
