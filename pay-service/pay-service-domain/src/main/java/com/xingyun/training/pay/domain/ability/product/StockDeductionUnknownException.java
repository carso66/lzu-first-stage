package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;

/**
 * 库存扣减请求已发起，但商品域的写入结果无法确认。
 * <p>W3 本轮第 8 步新增，供下单编排区分明确拒绝与结果未知。
 * <p>例如扣库存请求发出后连接断开，商品域既可能已更新库存，也可能还未处理。
 * 这个异常只记录无法确认这一事实。后续下单编排可以把相关 SKU 和数量标为待核对。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
public class StockDeductionUnknownException extends BizException {

    /** 将结果未知映射为支付服务的系统错误。 */
    public StockDeductionUnknownException() {
        super(ErrorCode.INTERNAL_ERROR);
    }
}
