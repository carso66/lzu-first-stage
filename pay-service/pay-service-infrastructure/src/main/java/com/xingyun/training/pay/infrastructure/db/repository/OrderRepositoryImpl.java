package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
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
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p> @description 订单仓储实现：基于 MyBatis-Plus，级联维护订单明细。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    public OrderRepositoryImpl(OrderMapper orderMapper, OrderItemMapper orderItemMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
    }

    @Override
    public Optional<Order> findByOrderNo(String orderNo) {
        OrderPO po = orderMapper.selectOne(new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getOrderNo, orderNo));
        if (po == null) {
            return Optional.empty();
        }
        Order order = OrderPOConverter.INSTANCE.toDomain(po);
        order.setItems(loadItems(orderNo));
        return Optional.of(order);
    }

    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
        LambdaQueryWrapper<OrderPO> wrapper = new LambdaQueryWrapper<OrderPO>()
                .eq(buyerId != null, OrderPO::getBuyerId, buyerId)
                .eq(status != null, OrderPO::getStatus, status == null ? null : status.name())
                .orderByDesc(OrderPO::getId);
        Page<OrderPO> result = orderMapper.selectPage(new Page<>(page, size), wrapper);
        List<OrderPO> records = result.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(Collections.emptyList(), result.getTotal(), page, size);
        }
        List<String> orderNos = records.stream().map(OrderPO::getOrderNo).toList();
        Map<String, List<OrderItem>> itemMap = orderItemMapper
                .selectList(new LambdaQueryWrapper<OrderItemPO>().in(OrderItemPO::getOrderNo, orderNos))
                .stream()
                .map(OrderItemPOConverter.INSTANCE::toDomain)
                .collect(Collectors.groupingBy(OrderItem::getOrderNo));
        List<Order> orders = records.stream().map(po -> {
            Order order = OrderPOConverter.INSTANCE.toDomain(po);
            order.setItems(itemMap.getOrDefault(po.getOrderNo(), new ArrayList<>()));
            return order;
        }).toList();
        return PageResult.of(orders, result.getTotal(), page, size);
    }

    @Override
    public Order save(Order order) {
        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);
        if (po == null || po.getId() != null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        orderMapper.insert(po);
        order.setId(po.getId());
        order.setCreatedAt(po.getCreatedAt());
        order.setUpdatedAt(po.getUpdatedAt());
        order.setVersion(po.getVersion());
        for (OrderItem item : order.getItems()) {
            item.setOrderNo(order.getOrderNo());
            OrderItemPO itemPO = OrderItemPOConverter.INSTANCE.toPO(item);
            if (itemPO == null || itemPO.getId() != null) {
                throw new BizException(PayServiceErrorCode.PARAM_ERROR);
            }
            itemPO.setOrderNo(order.getOrderNo());
            itemPO.setCreatedAt(now);
            itemPO.setUpdatedAt(now);
            itemPO.setVersion(0);
            orderItemMapper.insert(itemPO);
            item.setId(itemPO.getId());
            item.setCreatedAt(itemPO.getCreatedAt());
            item.setUpdatedAt(itemPO.getUpdatedAt());
            item.setVersion(itemPO.getVersion());
        }
        return order;
    }

    @Override
    public boolean updateStatus(String orderNo, OrderStatus from, OrderStatus to) {
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<OrderPO>()
                .set(OrderPO::getStatus, to.name())
                .set(OrderPO::getUpdatedAt, System.currentTimeMillis())
                .eq(OrderPO::getOrderNo, orderNo)
                .eq(OrderPO::getStatus, from.name()));
        return rows > 0;
    }

    private List<OrderItem> loadItems(String orderNo) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItemPO>()
                        .eq(OrderItemPO::getOrderNo, orderNo))
                .stream()
                .map(OrderItemPOConverter.INSTANCE::toDomain)
                .toList();
    }
}
