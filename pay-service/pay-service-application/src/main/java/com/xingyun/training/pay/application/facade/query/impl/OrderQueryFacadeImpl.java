package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.query.OrderQueryFacade;
import com.xingyun.training.pay.application.facade.support.FacadeResponseMapper;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单读用例编排实现。
 *
 * <p>仅通过用户能力解析当前买家、通过订单领域门面读取本地聚合；
 * 不直接查仓储，不调用商品域，明细始终读取下单快照。
 */
@Service
public class OrderQueryFacadeImpl implements OrderQueryFacade {

    private final UserAbilityProvider userAbilityProvider;
    private final OrderDomainFacade orderDomainFacade;

    /** 构造注入用户能力提供者与订单领域能力门面。 */
    public OrderQueryFacadeImpl(UserAbilityProvider userAbilityProvider,
                                OrderDomainFacade orderDomainFacade) {
        this.userAbilityProvider = userAbilityProvider;
        this.orderDomainFacade = orderDomainFacade;
    }

    /** 查询详情：先解析当前买家，再按单号查询并校验归属，最后映射字段。 */
    @Override
    public OrderResponse detail(String orderNo) {
        Long buyerId = userAbilityProvider.getDefault().currentBuyer().getBuyerId();
        Order order = orderDomainFacade.getByOrderNo(orderNo);
        OrderDomainService.assertOwner(order, buyerId);
        return FacadeResponseMapper.toOrderResponse(order);
    }

    /** 分页查询当前买家订单；分页/状态参数校验先于用户查询，非法时不产生任何远程调用。 */
    @Override
    public PageResult<OrderResponse> page(int page, int size, String status) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(ErrorCode.PARAM_ERROR, "分页参数不合法：page 从 1 开始，size 为 1～100");
        }
        OrderStatus filter = null;
        // 只有 null 与空串表示不过滤；仅含空白字符的字符串继续交给领域枚举解析并报 400。
        if (status != null && !status.isEmpty()) {
            filter = OrderStatus.from(status);
        }

        Long buyerId = userAbilityProvider.getDefault().currentBuyer().getBuyerId();
        PageResult<Order> result = orderDomainFacade.page(buyerId, page, size, filter);
        List<OrderResponse> responseList = result.getList() == null
                ? List.of()
                : result.getList().stream().map(FacadeResponseMapper::toOrderResponse).toList();
        return PageResult.of(responseList, result.getTotal(), result.getPage(), result.getSize());
    }
}
