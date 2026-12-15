package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.product.domain.aggregate.product.valueobject.SellerInfo;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：上游卖家响应到本地卖家快照的防腐转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class UserRpcConverterTest {

    @Test
    void mapsOnlyFieldsProductDomainNeeds() {
        // Arrange
        SellerResponse response = new SellerResponse();
        response.setSellerId(7L);
        response.setAccountId(70L);
        response.setStatus(1);
        response.setShopName("兰州小店");

        // Act
        SellerInfo seller = UserRpcConverter.INSTANCE.toSellerInfo(response);

        // Assert
        assertEquals(7L, seller.getSellerId());
        assertEquals(70L, seller.getAccountId());
        assertEquals(1, seller.getStatus());
    }

    @Test
    void nullResponseStaysNull() {
        // Act & Assert
        assertNull(UserRpcConverter.INSTANCE.toSellerInfo(null));
    }
}
