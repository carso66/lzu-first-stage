package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 用户服务响应 -> 商品域卖家快照的防腐转换器；
 * <p> 只取商品域需要的三个字段，上游加字段不会污染本域。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface UserRpcConverter {

    /** 静态转换器实例。 */
    UserRpcConverter INSTANCE = Mappers.getMapper(UserRpcConverter.class);

    /** 上游卖家响应转本地卖家快照。 */
    SellerInfo toSellerInfo(SellerResponse response);
}
