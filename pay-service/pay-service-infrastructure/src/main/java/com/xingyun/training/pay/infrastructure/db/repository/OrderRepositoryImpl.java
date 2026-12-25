package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.domain.constants.PageConstants;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.converter.OrderItemPOConverter;
import com.xingyun.training.pay.infrastructure.db.converter.OrderPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单聚合仓储；每个Mapper只访问单表，分页明细使用一次批量IN查询。
 * 写操作和锁定读取只加入调用方事务，不在仓储开启独立事务。
 * @author 郭子杰
 * @date 2026-12-25
 */
@Repository
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderMapper orders;
    private final OrderItemMapper items;

    /** 构造器注入单表Mapper。 */
    public OrderRepositoryImpl(OrderMapper orders, OrderItemMapper items) {
        this.orders = orders;
        this.items = items;
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Order> findByOrderNo(String orderNo) {
        RepositorySupport.requireBusinessNo(orderNo);
        return find(orders.selectOne(Wrappers.<OrderPO>lambdaQuery().eq(OrderPO::getOrderNo, orderNo)), false);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Order> findByOrderNoForUpdate(String orderNo) {
        RepositorySupport.requireBusinessNo(orderNo);
        OrderPO po = orders.selectOne(Wrappers.<OrderPO>lambdaQuery()
                .eq(OrderPO::getOrderNo, orderNo).last(RepositorySupport.FOR_UPDATE));
        return find(po, true);
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatusEnum status) {
        if (buyerId == null || buyerId <= 0 || page < PageConstants.MIN_VALUE
                || size < PageConstants.MIN_VALUE || size > PageConstants.MAX_SIZE) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        Page<OrderPO> result = orders.selectPage(new Page<>(page, size), Wrappers.<OrderPO>lambdaQuery()
                .eq(OrderPO::getBuyerId, buyerId)
                .eq(status != null, OrderPO::getStatus, OrderPOConverter.INSTANCE.fromStatus(status))
                .orderByDesc(OrderPO::getId));
        return PageResult.of(assemble(result.getRecords(), false), result.getTotal(), page, size);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Order save(Order order) {
        validateInsert(order);
        long now = System.currentTimeMillis();
        RepositorySupport.initialize(order, now);
        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);
        orders.insert(po);
        order.setId(po.getId());
        for (OrderItem item : order.getItems()) {
            RepositorySupport.initialize(item, now);
            OrderItemPO itemPO = OrderItemPOConverter.INSTANCE.toPO(item);
            itemPO.setOrderNo(order.getOrderNo());
            items.insert(itemPO);
            item.setId(itemPO.getId());
        }
        return order;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean updateStatus(String orderNo, OrderStatusEnum expectedStatus, OrderStatusEnum targetStatus) {
        RepositorySupport.requireBusinessNo(orderNo);
        if (expectedStatus == null || targetStatus == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        return orders.update(null, Wrappers.<OrderPO>lambdaUpdate()
                .eq(OrderPO::getOrderNo, orderNo).eq(OrderPO::getStatus, expectedStatus.name())
                .set(OrderPO::getStatus, targetStatus.name())
                .set(OrderPO::getUpdatedAt, System.currentTimeMillis())) == 1;
    }

    private void validateInsert(Order order) {
        RepositorySupport.requireNew(order);
        RepositorySupport.requireBusinessNo(order.getOrderNo());
        if (order.getBuyerId() == null || order.getBuyerId() <= 0 || order.getStatus() == null
                || order.getAmount() == null || order.getItems() == null || order.getItems().isEmpty()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        order.getItems().forEach(RepositorySupport::requireNew);
    }

    private Optional<Order> find(OrderPO po, boolean locked) {
        return po == null ? Optional.empty() : assemble(List.of(po), locked).stream().findFirst();
    }

    private List<Order> assemble(List<OrderPO> records, boolean locked) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<String> orderNos = records.stream().map(OrderPO::getOrderNo).toList();
        LambdaQueryWrapper<OrderItemPO> query = Wrappers.<OrderItemPO>lambdaQuery()
                .in(OrderItemPO::getOrderNo, orderNos).orderByAsc(OrderItemPO::getId);
        if (locked) {
            query.last(RepositorySupport.FOR_UPDATE);
        }
        Map<String, List<OrderItem>> grouped = items.selectList(query).stream().collect(Collectors.groupingBy(
                OrderItemPO::getOrderNo,
                Collectors.mapping(OrderItemPOConverter.INSTANCE::toDomain, Collectors.toList())));
        return records.stream().map(po -> {
            Order order = OrderPOConverter.INSTANCE.toDomain(po);
            order.setItems(grouped.getOrDefault(po.getOrderNo(), List.of()));
            return order;
        }).toList();
    }
}
