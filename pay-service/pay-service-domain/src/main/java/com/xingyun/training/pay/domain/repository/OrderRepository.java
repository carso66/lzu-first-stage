package com.xingyun.training.pay.domain.repository;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;

import java.util.Optional;

/**
 * 订单仓储接口（持久化契约，实现见第 7 步）。
 * 订单与明细按同一聚合读写；分页、时间戳和条件更新口径见技术方案 §5、§7。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 */
public interface OrderRepository {

    /** 按订单号读取订单聚合（含明细快照），不存在返回 empty。 */
    Optional<Order> findByOrderNo(String orderNo);

    /**
     * 按买家分页查询订单聚合（含明细）。
     * 只查本人（buyer_id = buyerId）；buyerId > 0、page >= 1、1 <= size <= 100，非法抛 PARAM_ERROR；
     * status 为 null 不过滤；排序 created_at DESC, id DESC；无匹配时 total=0，
     * 页码越界时 list=[] 且保留匹配总数。
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status);

    /** 同一事务保存订单及全部明细并回填 id；仓储设置 epoch 毫秒时间戳与 version=0，唯一约束冲突原样抛出。 */
    Order save(Order order);

    /**
     * 仅当状态为 CREATED 时改为 PAID，同时更新 updatedAt 并递增 version。
     * 影响 1 行返回 true，否则 false（不区分不存在或状态不符）。
     */
    boolean markPaidIfCreated(String orderNo);
}
