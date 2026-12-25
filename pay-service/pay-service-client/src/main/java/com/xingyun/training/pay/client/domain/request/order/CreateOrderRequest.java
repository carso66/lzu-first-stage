package com.xingyun.training.pay.client.domain.request.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

/**
 * 多 SKU 下单请求；买家身份、价格和总额均由服务端确定。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class CreateOrderRequest {

    /** 非空购买清单，校验每个元素及其字段；重复 SKU 在后续编排中合并。 */
    @NotEmpty(message = "至少一个商品")
    private List<@NotNull(message = "明细不能为空") @Valid OrderItemRequest> items;
}
