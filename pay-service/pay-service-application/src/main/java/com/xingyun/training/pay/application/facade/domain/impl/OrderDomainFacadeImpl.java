package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 订单领域能力门面的实现：只组合订单聚合仓储，不编排跨域调用，也不自行开启事务。
 * D09-A：下单的本地事务由 {@code OrderCmdFacadeImpl.create} 标注，本类 {@link #save(Order)} 不加事务注解。
 */
@Service
public class OrderDomainFacadeImpl implements OrderDomainFacade {

    private final OrderRepository orderRepository;

    /** 构造注入订单仓储；聚合写入、查询和条件更新的具体实现仍留在基础设施层。 */
    public OrderDomainFacadeImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /** 原样委托仓储保存聚合，唯一约束等持久化异常不在门面内吞掉。 */
    @Override
    public Order save(Order order) {
        return orderRepository.save(order);
    }

    /** 只把仓储的空结果转换为本域 5001 业务码；其他异常保持原样向上抛。 */
    @Override
    public Order getByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BizException(ErrorCode.ORDER_NOT_FOUND));
    }

    /** 宽容读取，保留仓储的 Optional 语义，供 mock-success 区分数据关系损坏。 */
    @Override
    public Optional<Order> findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo);
    }

    /** 分页条件与排序传给仓储，由仓储完成只查当前买家等查询约束。 */
    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
        return orderRepository.page(buyerId, page, size, status);
    }

    /** 委托条件更新并返回影响行数是否为一，业务层据此决定是否回滚或报非法状态。 */
    @Override
    public boolean markPaidIfCreated(String orderNo) {
        return orderRepository.markPaidIfCreated(orderNo);
    }
}
