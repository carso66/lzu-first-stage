package com.xingyun.training.pay.domain.aggregate.order.valueobject;

import lombok.Data;

/**
 * <p> @description 买家值对象：跨域返回的只读信息。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class BuyerInfo {
    private Long buyerId;
    private Long accountId;
    private String name;
    private Integer status;
}
