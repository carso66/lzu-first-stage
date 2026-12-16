package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

/**
 * <p> @description 覆盖保存类目属性 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributesSaveRequestVO {

    /** 类目 id */
    @NotNull(message = "类目 id 不能为空")
    private Long categoryId;

    /** 该类目最终的属性绑定集合，空集合表示全部解绑 */
    @NotNull(message = "属性集合不能为空，解绑全部请传空集合")
    private List<CategoryAttributeBindVO> attributes;
}