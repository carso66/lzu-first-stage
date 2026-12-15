package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;

import java.util.List;

/**
 * <p> @description 类目写操作门面：单聚合用例编排与事务边界由实现类承担。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryCmdFacade {

    /**
     * 新增类目：同级不重名、父类目须启用、计算 level。
     */
    CategoryResponse create(CategoryCreateRequest request);

    /**
     * 修改类目：parentId 非空时做防成环校验；同级不重名。
     */
    CategoryResponse update(CategoryUpdateRequest request);

    /**
     * 覆盖保存类目属性：差集即解绑，一次调用支持批量绑定与批量解绑。
     */
    List<CategoryAttributeResponse> saveAttributes(CategoryAttributesSaveRequest request);
}
