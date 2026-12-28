package com.xingyun.training.pay.infrastructure.port.rpc.user;

import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将买家与账号详情合并为支付域所需的资料。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface UserRpcConverter {

    /** 静态转换器实例。 */
    UserRpcConverter INSTANCE = Mappers.getMapper(UserRpcConverter.class);

    /** 保留买家资料的关联账号，并从账号详情读取实时状态。 */
    @Mapping(target = "accountId", source = "buyer.accountId")
    @Mapping(target = "name", source = "buyer.name")
    @Mapping(target = "status", source = "buyer.status")
    @Mapping(target = "accountStatus", source = "account.status")
    BuyerInfo toBuyerInfo(BuyerResponse buyer, AccountResponse account);
}
