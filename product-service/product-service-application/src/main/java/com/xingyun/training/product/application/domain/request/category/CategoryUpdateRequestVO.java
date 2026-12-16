package com.xingyun.training.product.application.domain.request.category;

import lombok.Data;

/**
 * <p> @description 变更类目 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class CategoryUpdateRequestVO {

    /** 新父类目 ID，省略时保留原父级，传 0 移到根级。 */
    private Long parentId;

    /** 名称。 */
    private String name;

    /** 同级排序值。 */
    private Integer sort;

    /** 启停状态。 */
    private Integer status;
}
