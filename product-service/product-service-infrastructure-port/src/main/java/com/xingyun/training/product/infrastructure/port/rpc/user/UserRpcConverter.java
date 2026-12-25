package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将用户服务卖家响应转换为商品域所需的资料快照。
 *
 * @author : 李松岩
 * @date : 2026-12-21
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface UserRpcConverter {

    /** 静态转换器实例。 */
    UserRpcConverter INSTANCE = Mappers.getMapper(UserRpcConverter.class);

    /** 映射卖家的关联账号和启用状态。 */
    SellerInfo toSellerInfo(SellerResponse response);
}
