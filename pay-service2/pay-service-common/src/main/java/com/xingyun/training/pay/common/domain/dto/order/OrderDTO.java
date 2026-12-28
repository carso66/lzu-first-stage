package com.xingyun.training.pay.common.domain.dto.order;

import lombok.Data;

import java.util.List;

/**
 * <p> @description 订单公共数据，承载订单及明细快照。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class OrderDTO {

    /** 业务订单号 */
    private String orderNo;
    /** 归属账号 ID */
    private Long accountId;
    /** 买家 ID */
    private Long buyerId;
    /** 订单状态编码 */
    private String status;
    /** 订单总金额，单位分 */
    private Long amount;
    /** 库存回补状态编码 */
    private String stockRestoreStatus;
    /** 订单明细快照 */
    private List<OrderItemDTO> items;
    /** 创建时间，毫秒 */
    private Long createdAt;
}
