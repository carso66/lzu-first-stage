package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;

/**
 * <p> @description 查询当前登录买家的订单及其商品快照。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface OrderQueryFacade {

    /** 按订单号查询当前账号的订单详情，返回下单时保存的商品快照。 */
    OrderResponse detail(String orderNo);

    /**
     * 分页查询当前账号的订单，按创建时间和主键倒序排列。
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数，须为正整数
     * @param status 订单状态编码，null 表示不按状态筛选
     * @return 包含订单及明细快照的分页结果，无匹配数据时列表为空
     */
    PageResult<OrderResponse> page(int page, int size, String status);
}
