package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.springframework.stereotype.Component;

/**
 * <p> @description 用户服务代理：复用 user-service-client 的 SellerFacade 契约查询卖家，处理「不存在」响应。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Component
public class UserProxy {

    private final SellerFacade sellerFacade;

    public UserProxy(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 按账号查询卖家，卖家不存在（下游 404）时返回空值。 */
    public SellerResponse findSellerByAccountId(Long accountId) {
        try {
            ApiResponse<SellerResponse> response = sellerFacade.detailByAccountId(accountId);
            return response == null ? null : response.getData();
        } catch (FeignException.NotFound exception) {
            return null;
        }
    }
}
