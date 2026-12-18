package com.xingyun.training.product.infrastructure.port.rpc;

import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** 复用用户服务的路径和响应类型，提供发布所需的两个读取接口。 */
@FeignClient(name = "user-service", contextId = "productUserProxy",
        url = "${product.user-service.url:}", configuration = UserFeignConfiguration.class)
public interface UserProxy {
    @GetMapping(UserApiConstants.SELLER_DETAIL)
    ApiResponse<SellerResponse> getSeller(@PathVariable("sellerId") Long sellerId);

    @GetMapping(UserApiConstants.ACCOUNT_DETAIL)
    ApiResponse<AccountResponse> getAccount(@PathVariable("accountId") Long accountId);
}
