package com.xingyun.training.product.client.request;

import com.xingyun.training.product.common.domain.constants.PageConstants;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/** 商品分页用例参数；不携带登录身份、卖家筛选或领域对象。 */
@Data
public class ProductPageRequest {
    /** 省略时第一页，显式null或非正数拒绝，不静默纠正。 */
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须为正整数")
    private Integer page = PageConstants.DEFAULT_PAGE;

    /** 省略时每页十条，负责人确认每页最多一百条。 */
    @NotNull(message = "每页条数不能为空")
    @Min(value = 1, message = "每页条数必须为正整数")
    @Max(value = PageConstants.MAX_SIZE, message = "每页条数不能超过100")
    private Integer size = PageConstants.DEFAULT_SIZE;

    /** Query按trim后查询，空白不筛选，不改写调用方的请求。 */
    private String keyword;

    /** 可不传；传入须为DRAFT/ON/OFF，不将未知值默认为不筛选。 */
    private String status;

    /** 精确直接类目筛选；不存在的正编号按无匹配返回空分页。 */
    @Positive(message = "类目编号必须为正整数")
    private Long categoryId;
}
