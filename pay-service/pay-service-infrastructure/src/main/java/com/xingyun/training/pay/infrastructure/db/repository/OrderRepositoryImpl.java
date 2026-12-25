package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import com.xingyun.training.pay.infrastructure.db.converter.OrderItemPOConverter;
import com.xingyun.training.pay.infrastructure.db.converter.OrderPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderItemMapper;
import com.xingyun.training.pay.infrastructure.db.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 使用单表 Mapper 读写订单主表和明细表。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    /** 订单主表 Mapper。 */
    private final OrderMapper orderMapper;

    /** 订单明细表 Mapper。 */
    private final OrderItemMapper itemMapper;

    /** {@inheritDoc} */

    @Override
    public Optional<Order> findByBuyerIdAndOrderNo(Long buyerId, String orderNo) {
        OrderPO row = orderMapper.selectOne(new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getBuyerId, buyerId)
                .eq(OrderPO::getOrderNo, orderNo));
        return Optional.ofNullable(row)
                .map(found -> toOrdersWithItems(List.of(found)).getFirst());
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
        var query = new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getBuyerId, buyerId)
                .orderByDesc(OrderPO::getCreatedAt, OrderPO::getId);
        if (status != null) {
            query.eq(OrderPO::getStatus, status.name());
        }

        Page<OrderPO> result = orderMapper.selectPage(new Page<>(page, size), query);
        return PageResult.of(toOrdersWithItems(result.getRecords()), result.getTotal(), page, size);
    }

    /**
     * {@inheritDoc}
     * <p>使用调用方开启的同一事务写入主单和明细。
     */
    @Override
    public Order save(Order order) {
        if (order == null || order.getId() != null || order.getItems() == null || order.getItems().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        OrderPO row = OrderPOConverter.INSTANCE.toPO(order);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        row.setVersion(BaseEntity.INITIAL_VERSION);
        if (orderMapper.insert(row) != 1 || row.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        List<OrderItem> items = order.getItems();
        List<Long> itemIds = new ArrayList<>(items.size());
        for (OrderItem item : items) {
            if (item == null || item.getId() != null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            OrderItemPO itemRow = OrderItemPOConverter.INSTANCE.toPO(item, row.getOrderNo());
            itemRow.setCreatedAt(now);
            itemRow.setUpdatedAt(now);
            itemRow.setVersion(BaseEntity.INITIAL_VERSION);
            if (itemMapper.insert(itemRow) != 1 || itemRow.getId() == null) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            itemIds.add(itemRow.getId());
        }

        fillInsertMetadata(order, row.getId(), now);
        for (int index = 0; index < items.size(); index++) {
            fillInsertMetadata(items.get(index), itemIds.get(index), now);
        }
        return order;
    }

    /** {@inheritDoc} */
    @Override
    public int markPaidIfCreated(String orderNo) {
        return orderMapper.update(null, new LambdaUpdateWrapper<OrderPO>()
                .eq(OrderPO::getOrderNo, orderNo)
                .eq(OrderPO::getStatus, OrderStatus.CREATED.name())
                .set(OrderPO::getStatus, OrderStatus.PAID.name())
                .set(OrderPO::getUpdatedAt, System.currentTimeMillis()));
    }

    /** 一次读取当前结果的明细，按订单号放回各自的订单。 */
    private List<Order> toOrdersWithItems(List<OrderPO> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        List<String> orderNos = rows.stream().map(OrderPO::getOrderNo).toList();
        List<OrderItemPO> itemRows = itemMapper.selectList(new LambdaQueryWrapper<OrderItemPO>()
                .in(OrderItemPO::getOrderNo, orderNos)
                .orderByAsc(OrderItemPO::getId));
        Map<String, List<OrderItem>> itemsByOrder = itemRows.stream().collect(Collectors.groupingBy(
                OrderItemPO::getOrderNo, Collectors.mapping(OrderItemPOConverter.INSTANCE::toDomain, Collectors.toList())));

        return rows.stream().map(row -> {
            Order order = OrderPOConverter.INSTANCE.toDomain(row);
            order.setItems(itemsByOrder.getOrDefault(row.getOrderNo(), List.of()));
            return order;
        }).toList();
    }

    /** 全部插入成功后，将持久化生成的字段回填到领域对象。 */
    private static void fillInsertMetadata(BaseEntity entity, Long id, long now) {
        entity.setId(id);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setVersion(BaseEntity.INITIAL_VERSION);
    }
}
