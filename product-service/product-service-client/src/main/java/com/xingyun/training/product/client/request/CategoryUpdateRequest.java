package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 修改类目请求。
 * <p> parentId 语义：null = 不改父级；0 = 升为顶级；其他 = 改父级并触发防成环校验。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryUpdateRequest {

    /** 类目 id */
    @NotNull(message = "类目 id 不能为空")
    private Long id;
    /** 父类目 id：null 不改，0 升为顶级，其他改父级 */
    private Long parentId;
    /** 类目名称，同级唯一 */
    private String name;
    /** 排序值 */
    private Integer sort;
    /** 状态码：1 启用 / 0 禁用 */
    private Integer status;
}
