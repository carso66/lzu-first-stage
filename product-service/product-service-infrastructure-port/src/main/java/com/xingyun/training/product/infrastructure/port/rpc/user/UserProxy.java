package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.infrastructure.port.config.UserFeignConfiguration;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * <p> @description 用户服务 Feign 客户端，声明商品域所需的卖家查询契约。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@FeignClient(name = "user-service", contextId = "userProxy", url = "${app.user-service.url:}",
        configuration = UserFeignConfiguration.class)
public interface UserProxy {

    /** 按账号 ID 查询关联卖家，路径与响应类型复用用户服务契约。 */
    @GetMapping(UserApiConstants.SELLER_BY_ACCOUNT_ID)
    ApiResponse<SellerResponse> findSellerByAccountId(@PathVariable("accountId") Long accountId);
}
