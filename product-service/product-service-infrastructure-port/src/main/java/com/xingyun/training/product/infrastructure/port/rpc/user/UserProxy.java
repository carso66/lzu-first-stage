package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.facade.SellerFacade;
import org.springframework.stereotype.Component;

/**
 * <p> @description 用户服务 RPC 代理：负责调用外部契约并把响应翻译成本地领域对象；
 * <p> 只做“取数 + 归一”，不做业务判定（启用/禁用判断在 UserAbilityImpl）。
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

    /**
     * 调用用户服务查询卖家；响应非成功或数据为空时统一按卖家不可用处理。
     */
    public SellerInfo querySeller(Long sellerId) {
        // 上、下游各有一个 ApiResponse，用 var 避免同名类混淆
        var response = sellerFacade.detail(sellerId);
        if (response == null || response.getData() == null || response.getCode() != 0) {
            throw new BizException(ProductServiceErrorCode.SELLER_UNAVAILABLE);
        }
        return UserRpcConverter.INSTANCE.toSellerInfo(response.getData());
    }
}
