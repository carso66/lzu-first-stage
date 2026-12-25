package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

/**
 * 订单聚合操作定义；实现中统一处理缺失订单，不调用其他 DomainFacade。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface OrderDomainFacade {

    /**
     * 新增订单及全部明细，回填主键；本地事务由 Cmd 管理。
     * @param order 已完成计价及快照构造的订单
     * @return 保存后的订单
     */
    Order create(Order order);

    /**
     * 读取订单和明细快照；不存在时抛 ORDER_NOT_FOUND。
     * @param orderNo 业务订单号
     * @return 完整订单
     */
    Order getByOrderNo(String orderNo);

    /**
     * 在调用方本地事务中锁定并读取订单；不存在时抛 ORDER_NOT_FOUND。
     * 支付创建、回调、取消统一先锁订单，再锁支付单。
     * @param orderNo 业务订单号
     * @return 当前完整订单
     */
    Order getByOrderNoForUpdate(String orderNo);

    /**
     * 按可信买家编号分页，回填本页明细；空页返回空集合。
     * @param buyerId 从登录上下文校验得到的买家档案编号
     * @param page 页号，从1开始
     * @param size 每页条数
     * @param status 可选状态，null 表示不筛选
     * @return 订单页
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatusEnum status);

    /**
     * 按预期原状态更新目标状态，只修改状态和更新时间。
     * @param orderNo 业务订单号
     * @param expectedStatus 允许更新的原状态
     * @param targetStatus 已经领域规则校验的目标状态
     * @return 是否恰好更新一行；false 必须由用例核实状态或回滚
     */
    boolean updateStatus(String orderNo, OrderStatusEnum expectedStatus, OrderStatusEnum targetStatus);
}
