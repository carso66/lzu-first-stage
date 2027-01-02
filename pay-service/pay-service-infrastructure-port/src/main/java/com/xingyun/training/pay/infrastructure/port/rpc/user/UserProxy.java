package com.xingyun.training.pay.infrastructure.port.rpc.user;

import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * <p> @description 调用 user-service 的 Feign 代理。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "user-service", contextId = "userProxy")
public interface UserProxy {

    @GetMapping("/api/buyers/{buyerId}")
    ApiResponse<BuyerResponse> detail(@PathVariable("buyerId") Long buyerId);
}
