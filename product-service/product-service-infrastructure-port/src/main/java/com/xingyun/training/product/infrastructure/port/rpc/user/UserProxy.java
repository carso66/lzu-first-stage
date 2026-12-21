package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 用户服务远程调用接口。
 */
@FeignClient(
        name = "user-service",
        contextId = "productUserProxy",
        configuration = UserFeignConfig.class
)
public interface UserProxy {

    /**
     * 根据卖家ID查询卖家详情。
     */
    @GetMapping("/api/sellers/{sellerId}")
    ApiResponse<SellerResponse> detail(
            @PathVariable("sellerId") Long sellerId
    );
}
