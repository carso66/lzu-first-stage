package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import org.springframework.stereotype.Component;

/**
 * <p> @description 用户服务代理：复用 SellerFacade 契约查询卖家，区分 404 / 401 / 403 / 下游不可用。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Component
public class UserProxy {

    private static final int NOT_FOUND = 404;
    private static final int UNAUTHORIZED = 401;
    private static final int FORBIDDEN = 403;

    private final SellerFacade sellerFacade;

    public UserProxy(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 按账号查询卖家；仅下游 404 视为卖家不存在，鉴权错误保留语义，其余故障统一 503。 */
    public SellerResponse findSellerByAccountId(Long accountId) {
        try {
            ApiResponse<SellerResponse> response = sellerFacade.detailByAccountId(accountId);
            return response == null ? null : response.getData();
        } catch (FeignException exception) {
            int status = exception.status();
            if (status == NOT_FOUND) {
                return null;
            }
            if (status == UNAUTHORIZED) {
                throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
            }
            if (status == FORBIDDEN) {
                throw new BizException(ProductServiceErrorCode.FORBIDDEN);
            }
            throw new BizException(ProductServiceErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
