package com.xingyun.training.pay.client.domain.request.order;

import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.validation.EnumValue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 当前登录买家的订单分页条件；不接收 buyerId。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class OrderPageRequest {

    /** 页号，从 1 开始。 */
    @NotNull(message = "页号不能为空")
    @Min(value = PageConstants.MIN_VALUE, message = "页号至少为 1")
    private Integer page = PageConstants.DEFAULT_PAGE;

    /** 每页条数，范围 1 到 100。 */
    @NotNull(message = "每页条数不能为空")
    @Min(value = PageConstants.MIN_VALUE, message = "每页条数至少为 1")
    @Max(value = PageConstants.MAX_SIZE, message = "每页条数最多为 100")
    private Integer size = PageConstants.DEFAULT_SIZE;

    /** 可选精确状态名称；null 表示不筛选，空白和未知值拒绝。 */
    @EnumValue(value = OrderStatusEnum.class, message = "订单状态非法")
    private String status;
}
