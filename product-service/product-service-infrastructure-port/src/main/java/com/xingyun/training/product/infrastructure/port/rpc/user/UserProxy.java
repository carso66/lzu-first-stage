package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import feign.FeignException;
import org.springframework.stereotype.Component;

/**
 * <p> @description 调用用户服务的卖家查询契约，将响应和错误转换为商品服务内部类型。
 *
 * @author : 李松岩
 * @date : 2026-12-21
 **/
@Component
public class UserProxy {

    /** 用户服务 client 模块提供的卖家接口。 */
    private final SellerFacade sellerFacade;

    /** 注入卖家 Feign 客户端。 */
    public UserProxy(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 按账号查询卖家快照，卖家不存在时返回空。 */
    public SellerInfo querySellerByAccountId(Long accountId) {
        ApiResponse<SellerResponse> response;
        try {
            response = sellerFacade.detailByAccountId(accountId);
        } catch (FeignException.NotFound exception) {
            return null;
        } catch (FeignException.Unauthorized exception) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        } catch (FeignException.Forbidden exception) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        if (response == null) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
        if (response.getCode() == UserServiceErrorCode.UNAUTHORIZED.getCode()) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        if (response.getCode() == UserServiceErrorCode.FORBIDDEN.getCode()) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
        if (response.getCode() != UserServiceErrorCode.SUCCESS.getCode()) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
        return UserRpcConverter.INSTANCE.toSellerInfo(response.getData());
    }
}
