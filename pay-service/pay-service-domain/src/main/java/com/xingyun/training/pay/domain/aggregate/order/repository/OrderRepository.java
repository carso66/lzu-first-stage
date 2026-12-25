package com.xingyun.training.pay.domain.aggregate.order.repository;

import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

import java.util.Optional;

/**
 * 订单聚合仓储契约；仅使用领域对象，Mapper 各操作单表，禁止跨库访问。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
public interface OrderRepository {

    /**
     * 查询订单及全部已保存明细；无记录返回 Optional.empty()。
     * @param orderNo 业务订单号
     * @return 完整订单快照
     */
    Optional<Order> findByOrderNo(String orderNo);

    /**
     * 在调用方本地事务中先锁 orders 行，再读取明细；无记录返回 empty。
     * 此锁应先于任何 payment 行锁获取。
     * @param orderNo 业务订单号
     * @return 当前订单及明细
     */
    Optional<Order> findByOrderNoForUpdate(String orderNo);

    /**
     * 只查询指定买家的订单，批量回填本页明细，禁止 N+1 和跨表 JOIN。
     * @param buyerId 已校验的买家档案编号
     * @param page 页号，从1开始
     * @param size 每页条数
     * @param status 可选状态，null 表示不筛选
     * @return 非空分页对象，无数据时 list 为空集合
     */
    PageResult<Order> page(Long buyerId, int page, int size, OrderStatusEnum status);

    /**
     * 只新增主订单及全部明细，并回填主键；明细的 orderNo 从聚合根获得。
     * 必须处于调用方 Cmd 的本地事务中，不在仓储内发远程请求。
     * @param order 已完成规则校验的完整订单
     * @return 保存后的聚合根
     */
    Order save(Order order);

    /**
     * 通过业务号及预期原状态执行原子条件更新，仅修改状态和更新时间。
     * @param orderNo 业务订单号
     * @param expectedStatus 预期原状态
     * @param targetStatus 已通过领域规则检查的目标状态
     * @return 是否恰好影响一行；false 交给上层核实，禁止整对象覆盖
     */
    boolean updateStatus(String orderNo, OrderStatusEnum expectedStatus, OrderStatusEnum targetStatus);
}
