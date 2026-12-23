package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;

import java.util.Optional;

/**
 * 订单领域能力门面：组合仓储，向应用用例提供聚合级操作并返回领域对象。
 * 实现类在第 9 步放到 domain.impl；Cmd/Query 编排层不得绕过门面直接调用仓储。
 */
public interface OrderDomainFacade {

    /**
     * 保存订单聚合：orders 与 order_item 原子写入并回填主键。
     * D09-A：下单事务由 OrderCmdFacadeImpl.create 开启，本方法不单独标事务。
     */
    Order save(Order order);

    /**
     * 按订单号查询；不存在抛 BizException(ORDER_NOT_FOUND 5001)。
     */
    Order getByOrderNo(String orderNo);

    /**
     * 宽容读取：不存在返回 Optional.empty()，不抛异常。
     * mock-success 对空结果按数据关系损坏处理（记录 ERROR，抛 INTERNAL_ERROR 500），
     * 不透传 ORDER_NOT_FOUND/404。
     */
    Optional<Order> findByOrderNo(String orderNo);

    /**
     * 分页查询指定买家的订单，按 created_at DESC, id DESC 排序；
     * page 从 1 开始、size 为 1～100，status 为 null 时不过滤；空结果返回空列表且 total=0。
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status);

    /**
     * 仅把 CREATED 状态的订单条件更新为 PAID，返回影响行数是否等于 1；
     * 非 CREATED 返回 false，不抛异常。
     */
    boolean markPaidIfCreated(String orderNo);
}
