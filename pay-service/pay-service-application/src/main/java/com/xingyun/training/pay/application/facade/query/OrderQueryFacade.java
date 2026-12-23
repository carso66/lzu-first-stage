package com.xingyun.training.pay.application.facade.query;

import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.PageResult;

/** 订单读用例的应用层编排入口（同进程调用，不是 HTTP/Feign 契约）。 */
public interface OrderQueryFacade {

    /**
     * 查询订单详情（含下单快照）；先解析当前买家，再查订单：
     * 不存在返回 ORDER_NOT_FOUND(5001)，非本人返回 FORBIDDEN(403)，详见 §7.4。
     */
    OrderResponse detail(String orderNo);

    /**
     * 分页查询当前买家的订单，按 created_at DESC, id DESC 排序；空结果返回空列表、total=0。
     * page 从 1 开始，size 为 1～100；status 按枚举精确匹配，null 或空串 "" 不过滤，
     * 仅含空白字符的字符串按非法枚举返回 PARAM_ERROR(400)。
     */
    PageResult<OrderResponse> page(int page, int size, String status);
}
