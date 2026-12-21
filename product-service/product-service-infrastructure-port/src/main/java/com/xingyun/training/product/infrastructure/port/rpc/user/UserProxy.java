package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * <p> @description 用户服务代理：跨服务 Feign 查询卖家详情（防腐端口，不放商品域业务规则）。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@FeignClient(name = "user-service", contextId = "userProxy")
public interface UserProxy {

    /** 按卖家 ID 查详情，对应 user-service 的 SellerFacade.detail，复用其 DTO 类型。 */
    @GetMapping("/api/sellers/{sellerId}")
    ApiResponse<SellerResponse> detail(@PathVariable("sellerId") Long sellerId);
}
