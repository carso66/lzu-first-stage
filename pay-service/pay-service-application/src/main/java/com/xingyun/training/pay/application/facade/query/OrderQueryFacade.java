package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.PageResult;

/**
 * 订单查询用例，由对外门面传入已解析的买家身份。
 * <p>W3 本轮第 3 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public interface OrderQueryFacade {

    /**
     * 查询本人订单及已保存的成交快照。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param orderNo 订单号
     * @return 本人订单详情
     * @throws com.xingyun.training.pay.common.exception.BizException 订单不存在或归属不匹配时，错误码为 {@code ORDER_NOT_FOUND}
     */
    OrderResponse detail(Long buyerId, String orderNo);

    /**
     * 按买家分页查询订单，传入状态时按订单状态枚举解析。
     *
     * @param buyerId 可信登录身份对应的真实买家 ID
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param status 状态名称，{@code null} 表示查询全部状态
     * @return 本人订单分页，无数据时返回空分页
     */
    PageResult<OrderResponse> page(Long buyerId, int page, int size, String status);
}
