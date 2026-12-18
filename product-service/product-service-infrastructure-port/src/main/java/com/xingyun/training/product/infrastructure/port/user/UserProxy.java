package com.xingyun.training.product.infrastructure.port.user;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", contextId = "productUserProxy")
public interface UserProxy {
    @GetMapping("/api/sellers/{sellerId}")
    ApiResponse<SellerResponse> detail(@PathVariable("sellerId") Long sellerId);
}
