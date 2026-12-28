package com.xingyun.training.pay.domain.aggregate.order.root;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.model.BaseEntity;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单聚合根：管理订单基本信息及全部成交明细快照。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class Order extends BaseEntity {

    /** 业务订单号，唯一标识一次购买。 */
    private String orderNo;

    /** 买家档案编号，对应 buyer.id，由已校验的登录身份确定。 */
    private Long buyerId;

    /** 订单状态；新订单由应用流程明确设置为 CREATED。 */
    private OrderStatusEnum status;

    /** 订单总金额，单位分，由服务端累加明细金额得到。 */
    private Long amount;

    /** 订单内部明细；历史查询读取已保存的商品快照。 */
    private List<OrderItem> items;
}
