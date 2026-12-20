package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 用户服务返回的卖家信息。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SellerResponse {

    /**
     * 卖家ID。
     */
    private Long sellerId;

    /**
     * 关联账号ID。
     */
    private Long accountId;

    /**
     * 卖家状态，1启用，0禁用。
     */
    private Integer status;
}