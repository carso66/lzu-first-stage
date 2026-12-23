package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.common.domain.dto.PageResult;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;

import java.util.Collection;
import java.util.Map;

/**
 * <p> @description 订单领域门面，定义订单持久化与下单所需的外部能力。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface OrderDomainFacade {

    /** 按登录账号查询买家资料，未关联买家时抛出 FORBIDDEN。 */
    BuyerInfo getBuyerByAccountId(Long accountId);

    /** 按规格 ID 查询规格及所属商品资料，本次读取复用相同商品的查询结果。 */
    Map<Long, SkuInfo> getSkus(Collection<Long> skuIds);

    /** 在本地事务外按订单号及明细整批扣减库存，仅在确认整批成功时正常返回。 */
    void deductStock(Order order);

    /** 在本地事务外按原订单号幂等回补库存，仅在确认已回补时正常返回。 */
    void restoreStock(String orderNo);

    /** 新增订单及全部明细快照，返回回填主键后的订单聚合。 */
    Order save(Order order);

    /** 按订单号与账号查询订单及明细快照，无匹配订单时抛出 ORDER_NOT_FOUND。 */
    Order getByOrderNoAndAccountId(String orderNo, Long accountId);

    /** 在调用方的本地事务内锁定本人订单主记录，无匹配订单时抛出 ORDER_NOT_FOUND。 */
    Order lockByOrderNoAndAccountId(String orderNo, Long accountId);

    /** 按账号及可选状态分页查询并批量回填明细，空页返回空列表。 */
    PageResult<Order> page(Long accountId, int page, int size, OrderStatusEnum status);

    /** 将已锁定订单从 CREATED 条件更新为 PAID，未恰好更新一行时抛出 INVALID_STATUS。 */
    void markPaid(Order order);

    /** 将已锁定订单从 CREATED 条件更新为 CANCELLED，同时将回补进度设为 PENDING。 */
    void cancel(Order order);

    /** 确认回补后，按订单号和账号将已取消订单的回补进度从 PENDING 条件更新为 SUCCESS。 */
    void markStockRestored(String orderNo, Long accountId);
}
