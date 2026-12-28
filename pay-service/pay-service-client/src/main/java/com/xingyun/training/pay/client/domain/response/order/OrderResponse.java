package com.xingyun.training.pay.client.domain.response.order;

import com.xingyun.training.pay.common.domain.dto.OrderItemDTO;
import java.util.List;
import lombok.Data;

/**
 * 订单结果；字段保持原契约，明细使用名词 DTO 表达快照。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class OrderResponse {

    /** 业务订单号。 */
    private String orderNo;

    /** 订单所属买家档案编号。 */
    private Long buyerId;

    /** 订单状态名称 CREATED、PAID 或 CANCELLED。 */
    private String status;

    /** 订单总金额，单位分。 */
    private Long amount;

    /** 成交明细快照列表，空结果使用空集合。 */
    private List<OrderItemDTO> items;

    /** 创建时间，毫秒时间戳。 */
    private Long createdAt;
}
