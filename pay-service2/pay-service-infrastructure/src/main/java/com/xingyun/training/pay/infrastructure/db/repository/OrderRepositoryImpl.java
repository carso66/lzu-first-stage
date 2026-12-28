package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.converter.OrderItemPOConverter;
import com.xingyun.training.pay.infrastructure.db.converter.OrderPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p> @description 持久化订单及成交快照，提供分页、加锁查询和条件状态更新。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    private static final String FOR_UPDATE = "FOR UPDATE";

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    /** 按订单号查询订单及明细快照。 */
    @Override
    public Optional<Order> findByOrderNo(String orderNo) {
        return findOrder(byOrderNo(orderNo)).map(this::loadItems);
    }

    /** 按订单号和归属账号查询订单及明细快照。 */
    @Override
    public Optional<Order> findByOrderNoAndAccountId(String orderNo, Long accountId) {
        return findOrder(byOrderNo(orderNo).eq(OrderPO::getAccountId, accountId)).map(this::loadItems);
    }

    /** 在调用方事务内按订单号和归属账号锁定订单主记录。 */
    @Override
    public Optional<Order> findByOrderNoAndAccountIdForUpdate(String orderNo, Long accountId) {
        return findOrder(byOrderNo(orderNo).eq(OrderPO::getAccountId, accountId).last(FOR_UPDATE));
    }

    /** 在调用方事务内按订单号锁定订单主记录。 */
    @Override
    public Optional<Order> findByOrderNoForUpdate(String orderNo) {
        return findOrder(byOrderNo(orderNo).last(FOR_UPDATE));
    }

    /** 按账号和可选状态分页，批量回填按主键升序排列的明细。 */
    @Override
    public PageResult<Order> page(Long accountId, int page, int size, OrderStatusEnum status) {
        LambdaQueryWrapper<OrderPO> query = new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getAccountId, accountId)
                .orderByDesc(OrderPO::getCreatedAt, OrderPO::getId);
        if (status != null) {
            query.eq(OrderPO::getStatus, status.getCode());
        }
        Page<OrderPO> result = orderMapper.selectPage(new Page<>(page, size), query);
        List<OrderPO> records = result.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), result.getTotal(), page, size);
        }

        List<String> orderNos = records.stream().map(OrderPO::getOrderNo).toList();
        Map<String, List<OrderItem>> itemsByOrderNo = orderItemMapper.selectList(
                        new LambdaQueryWrapper<OrderItemPO>()
                                .in(OrderItemPO::getOrderNo, orderNos)
                                .orderByAsc(OrderItemPO::getId))
                .stream()
                .collect(Collectors.groupingBy(OrderItemPO::getOrderNo,
                        Collectors.mapping(OrderItemPOConverter.INSTANCE::toDomain, Collectors.toList())));
        List<Order> orders = records.stream().map(po -> {
            Order order = OrderPOConverter.INSTANCE.toDomain(po);
            order.setItems(itemsByOrderNo.getOrDefault(po.getOrderNo(), List.of()));
            return order;
        }).toList();
        return PageResult.of(orders, result.getTotal(), page, size);
    }

    /** 在调用方事务内新增订单和全部明细，写入成功后回填主键及审计字段。 */
    @Override
    public Order save(Order order) {
        if (order == null || order.getId() != null || order.getOrderInfo() == null || order.getItems() == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (po.getStatus() == null) {
            po.setStatus(OrderStatusEnum.CREATED.getCode());
        }
        if (po.getStockRestoreStatus() == null) {
            po.setStockRestoreStatus(StockRestoreStatusEnum.NONE.getCode());
        }
        List<OrderItem> items = order.getItems();
        List<OrderItemPO> itemPOs = items.stream()
                .map(item -> toNewItemPO(item, po.getOrderNo(), now))
                .toList();

        orderMapper.insert(po);
        for (OrderItemPO itemPO : itemPOs) {
            orderItemMapper.insert(itemPO);
        }

        fillInsertedFields(order, po.getId(), now);
        order.getOrderInfo().setStatus(OrderStatusEnum.from(po.getStatus()));
        order.getOrderInfo().setStockRestoreStatus(StockRestoreStatusEnum.from(po.getStockRestoreStatus()));
        for (int index = 0; index < items.size(); index++) {
            fillInsertedFields(items.get(index), itemPOs.get(index).getId(), now);
        }
        return order;
    }

    /** 将 CREATED 订单条件更新为 PAID，返回实际影响行数。 */
    @Override
    public int markPaid(String orderNo, Long updatedAt) {
        return orderMapper.update(null, byOrderNoAndStatus(orderNo, OrderStatusEnum.CREATED)
                .set(OrderPO::getStatus, OrderStatusEnum.PAID.getCode())
                .set(OrderPO::getUpdatedAt, updatedAt));
    }

    /** 将本人 CREATED 订单条件更新为 CANCELLED，并标记库存待回补。 */
    @Override
    public int cancel(String orderNo, Long accountId, Long updatedAt) {
        return orderMapper.update(null, byOrderNoAndStatus(orderNo, OrderStatusEnum.CREATED)
                .eq(OrderPO::getAccountId, accountId)
                .set(OrderPO::getStatus, OrderStatusEnum.CANCELLED.getCode())
                .set(OrderPO::getStockRestoreStatus, StockRestoreStatusEnum.PENDING.getCode())
                .set(OrderPO::getUpdatedAt, updatedAt));
    }

    /** 确认本人已取消订单的待回补状态，返回实际影响行数。 */
    @Override
    public int markStockRestored(String orderNo, Long accountId, Long updatedAt) {
        return orderMapper.update(null, byOrderNoAndStatus(orderNo, OrderStatusEnum.CANCELLED)
                .eq(OrderPO::getAccountId, accountId)
                .eq(OrderPO::getStockRestoreStatus, StockRestoreStatusEnum.PENDING.getCode())
                .set(OrderPO::getStockRestoreStatus, StockRestoreStatusEnum.SUCCESS.getCode())
                .set(OrderPO::getUpdatedAt, updatedAt));
    }

    private LambdaQueryWrapper<OrderPO> byOrderNo(String orderNo) {
        return new LambdaQueryWrapper<OrderPO>().eq(OrderPO::getOrderNo, orderNo);
    }

    private Optional<Order> findOrder(LambdaQueryWrapper<OrderPO> query) {
        return Optional.ofNullable(orderMapper.selectOne(query)).map(OrderPOConverter.INSTANCE::toDomain);
    }

    private Order loadItems(Order order) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItemPO>()
                        .eq(OrderItemPO::getOrderNo, order.getOrderInfo().getOrderNo())
                        .orderByAsc(OrderItemPO::getId))
                .stream().map(OrderItemPOConverter.INSTANCE::toDomain).toList();
        order.setItems(items);
        return order;
    }

    private OrderItemPO toNewItemPO(OrderItem item, String orderNo, long now) {
        if (item == null || item.getId() != null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        OrderItemPO po = OrderItemPOConverter.INSTANCE.toPO(item);
        po.setOrderNo(orderNo);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        return po;
    }

    private void fillInsertedFields(BaseEntity entity, Long id, long now) {
        entity.setId(id);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setVersion(BaseEntity.INITIAL_VERSION);
    }

    private LambdaUpdateWrapper<OrderPO> byOrderNoAndStatus(String orderNo, OrderStatusEnum status) {
        return new LambdaUpdateWrapper<OrderPO>()
                .eq(OrderPO::getOrderNo, orderNo)
                .eq(OrderPO::getStatus, status.getCode());
    }
}
