package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.springframework.stereotype.Component;

/**
 * <p> @description 用户服务代理，适配共享 SellerFacade 契约并处理卖家不存在的响应。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@Component
public class UserProxy {

    /** 用户服务提供的卖家查询契约。 */
    private final SellerFacade sellerFacade;

    /** 注入 user-service-client 提供的 OpenFeign Facade。 */
    public UserProxy(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 按账号查询卖家，卖家不存在时返回空值。 */
    public SellerResponse findSellerByAccountId(Long accountId) {
        try {
            ApiResponse<SellerResponse> response = sellerFacade.detailByAccountId(accountId);
            return response == null ? null : response.getData();
        } catch (FeignException.NotFound exception) {
            return null;
        }
    }
}
