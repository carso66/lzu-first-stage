package com.xingyun.training.pay.infrastructure.repository.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 订单聚合的 MyBatis-Plus 仓储实现。
 *
 * <p>保存只负责 orders/order_item 的持久化与元数据回填，不替外层开启或提交事务；
 * 条件更新使用 WHERE 旧状态保证并发下只有一次状态流转成功。
 */
@Repository
public class OrderRepositoryImpl implements OrderRepository {
    /** 与 orders.order_no / order_item.order_no 的列长度保持一致。 */
    private static final int ORDER_NO_MAX_LENGTH = 64;
    /** 与 order_item.product_name 的列长度保持一致。 */
    private static final int PRODUCT_NAME_MAX_LENGTH = 128;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    /** 构造注入两个单表 Mapper，转换器继续使用编译生成的静态实例。 */
    public OrderRepositoryImpl(OrderMapper orderMapper, OrderItemMapper orderItemMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
    }

    /** 按业务唯一键查主表，再用一次 IN 查询补齐该订单的明细，避免逐条订单查明细。 */
    @Override
    public Optional<Order> findByOrderNo(String orderNo) {
        requireOrderNo(orderNo);
        OrderPO root = orderMapper.selectOne(new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getOrderNo, orderNo));
        if (root == null) {
            return Optional.empty();
        }
        return Optional.of(toAggregates(List.of(root)).get(0));
    }

    /** 先按买家/状态和稳定排序分页查主表，再一次性加载当前页所有明细。 */
    @Override
    public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
        if (buyerId == null || buyerId <= 0 || page < 1 || size < 1 || size > 100) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        LambdaQueryWrapper<OrderPO> query = new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getBuyerId, buyerId)
                .eq(status != null, OrderPO::getStatus, status == null ? null : status.name())
                .orderByDesc(OrderPO::getCreatedAt)
                .orderByDesc(OrderPO::getId);
        Page<OrderPO> result = orderMapper.selectPage(new Page<>(page, size), query);
        // 超出末页时 records 为空，但 total 仍是匹配总数，直接交给调用方保留。
        List<Order> orders = toAggregates(result.getRecords());
        return PageResult.of(orders, result.getTotal(), page, size);
    }

    /**
     * 入库前按聚合不变量做防御校验，错误输入在发 SQL 前即抛 PARAM_ERROR。
     * 校验全部通过后先插主表（取回自增主键），再逐条插明细；全部成功才回填领域对象元数据。
     * 本方法不捕获唯一约束等数据库异常，由外层 Spring 事务整体回滚。
     */
    @Override
    public Order save(Order order) {
        validateForSave(order);
        OrderPO rootPO = OrderPOConverter.INSTANCE.toPO(order);
        long now = System.currentTimeMillis();
        rootPO.setCreatedAt(now);
        rootPO.setUpdatedAt(now);
        rootPO.setVersion(0);
        if (orderMapper.insert(rootPO) != 1 || rootPO.getId() == null || rootPO.getId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        List<OrderItemPO> itemPOs = new ArrayList<>(order.getItems().size());
        for (OrderItem item : order.getItems()) {
            OrderItemPO itemPO = OrderPOConverter.INSTANCE.toPO(item);
            itemPO.setCreatedAt(now);
            itemPO.setUpdatedAt(now);
            itemPO.setVersion(0);
            if (orderItemMapper.insert(itemPO) != 1 || itemPO.getId() == null || itemPO.getId() <= 0) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            itemPOs.add(itemPO);
        }

        // 只有全部行插入成功后才回填，失败时不给领域对象留下“已保存”的假象。
        order.setId(rootPO.getId());
        order.setCreatedAt(rootPO.getCreatedAt());
        order.setUpdatedAt(rootPO.getUpdatedAt());
        order.setVersion(rootPO.getVersion());
        for (int i = 0; i < order.getItems().size(); i++) {
            OrderItem item = order.getItems().get(i);
            OrderItemPO itemPO = itemPOs.get(i);
            item.setId(itemPO.getId());
            item.setCreatedAt(itemPO.getCreatedAt());
            item.setUpdatedAt(itemPO.getUpdatedAt());
            item.setVersion(itemPO.getVersion());
        }
        return order;
    }

    /** 只更新订单状态、更新时间和版本；WHERE 旧状态保证并发下不会重复流转。 */
    @Override
    public boolean markPaidIfCreated(String orderNo) {
        requireOrderNo(orderNo);
        LambdaUpdateWrapper<OrderPO> update = new LambdaUpdateWrapper<OrderPO>()
                .eq(OrderPO::getOrderNo, orderNo)
                .eq(OrderPO::getStatus, OrderStatus.CREATED.name())
                .set(OrderPO::getStatus, OrderStatus.PAID.name())
                .set(OrderPO::getUpdatedAt, System.currentTimeMillis())
                .setSql("version = version + 1");
        return orderMapper.update(null, update) == 1;
    }

    /** 将主表行与其明细组装为领域聚合；明细只按 order_no 在本次查询中批量取回。 */
    private List<Order> toAggregates(List<OrderPO> roots) {
        if (roots.isEmpty()) {
            return List.of();
        }
        List<String> orderNos = roots.stream().map(OrderPO::getOrderNo).toList();
        List<OrderItemPO> itemPOs = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItemPO>()
                .in(OrderItemPO::getOrderNo, orderNos)
                .orderByAsc(OrderItemPO::getId));
        Map<String, List<OrderItem>> itemsByOrderNo = itemPOs.stream()
                .map(OrderPOConverter.INSTANCE::toDomain)
                .collect(Collectors.groupingBy(OrderItem::getOrderNo));
        return roots.stream().map(root -> {
            List<OrderItem> items = itemsByOrderNo.get(root.getOrderNo());
            if (items == null || items.isEmpty()) {
                // 主表存在而明细全无，说明库内数据已破坏 Order“至少一条明细”的聚合不变量。
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            Order order = OrderPOConverter.INSTANCE.toDomain(root);
            order.setItems(new ArrayList<>(items));
            return order;
        }).toList();
    }

    /** 业务编号不能为空或超长，避免生成无条件查询或明显不合法的 SQL 参数。 */
    private void requireOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank() || orderNo.length() > ORDER_NO_MAX_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    /**
     * 保存前校验新增对象与聚合不变量；这里只做技术性入库防御，
     * 不改变领域层负责的状态机、快照计价与重复 SKU 等业务规则。
     */
    private void validateForSave(Order order) {
        if (order == null || order.getId() != null || order.getBuyerId() == null || order.getBuyerId() <= 0
                || order.getStatus() == null || order.getAmount() == null || order.getAmount() < 0
                || order.getOrderNo() == null || order.getOrderNo().isBlank()
                || order.getOrderNo().length() > ORDER_NO_MAX_LENGTH
                || order.getItems() == null || order.getItems().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        long total = 0;
        for (OrderItem item : order.getItems()) {
            if (item == null || item.getId() != null
                    || item.getOrderNo() == null || !item.getOrderNo().equals(order.getOrderNo())
                    || item.getSkuId() == null || item.getSkuId() <= 0
                    || item.getProductName() == null || item.getProductName().isBlank()
                    || item.getProductName().length() > PRODUCT_NAME_MAX_LENGTH
                    || item.getPrice() == null || item.getPrice() < 0
                    || item.getQuantity() == null || item.getQuantity() < 1) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            long expectedAmount;
            try {
                expectedAmount = Math.multiplyExact(item.getPrice(), (long) item.getQuantity());
                total = Math.addExact(total, expectedAmount);
            } catch (ArithmeticException exception) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            if (item.getAmount() == null || item.getAmount() != expectedAmount) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
        }
        if (order.getAmount() != total) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }
}
