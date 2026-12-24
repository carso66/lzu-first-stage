package com.xingyun.training.pay.application.domain.request.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 订单分页的 HTTP 查询参数 VO。
 *
 * <p>缺省时使用 page=1、size=10；显式传入非法值直接返回 400，不做静默纠正。
 * status 只原样传给查询用例，由用例按枚举精确解析。</p>
 */
@Data
@Schema(description = "订单分页查询参数，使用 URL 查询参数传入，无请求体")
public class OrderPageRequestVO {

    /** 页码，默认 1，必须大于等于 1。 */
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码必须从 1 开始")
    @Schema(description = "页码，从 1 开始", defaultValue = "1", example = "1")
    private Integer page = 1;

    /** 每页条数，默认 10，范围 1～100。 */
    @NotNull(message = "每页条数不能为空")
    @Min(value = 1, message = "每页条数必须为正整数")
    @Max(value = 100, message = "每页条数不能超过 100")
    @Schema(description = "每页条数，范围 1～100", defaultValue = "10", example = "10")
    private Integer size = 10;

    /** 可选状态过滤；null 或空串不过滤，其余值交给用例严格匹配枚举。 */
    @Schema(description = "可选订单状态过滤；省略或空串表示不过滤",
            allowableValues = {"CREATED", "PAID", "CANCELLED"})
    private String status;
}
