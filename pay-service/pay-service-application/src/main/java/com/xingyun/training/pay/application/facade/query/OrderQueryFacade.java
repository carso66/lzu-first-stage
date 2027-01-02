package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;

/**
 * <p> @description 订单查询门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface OrderQueryFacade {

    OrderResponse detail(String orderNo);

    PageResult<OrderResponse> page(int page, int size, String status);
}
