package com.xingyun.training.product.infrastructure.port.rpc.user;

import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证用户服务卖家查询契约适配及卖家不存在时的返回值。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
class UserProxyTest {

    /** 用户服务查询成功时返回卖家数据。 */
    @Test
    void returnsSellerDataFromUserServiceContract() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        SellerResponse seller = new SellerResponse();
        seller.setAccountId(42L);
        ApiResponse<SellerResponse> response = new ApiResponse<>(0, "成功", seller);
        when(sellerFacade.detailByAccountId(42L)).thenReturn(response);
        UserProxy userProxy = new UserProxy(sellerFacade);

        // Act
        var actual = userProxy.findSellerByAccountId(42L);

        // Assert
        assertSame(seller, actual);
    }

    /** 用户服务报告卖家不存在时返回空值。 */
    @Test
    void returnsNullWhenUserServiceReportsSellerNotFound() {
        // Arrange
        SellerFacade sellerFacade = mock(SellerFacade.class);
        Request request = Request.create(Request.HttpMethod.GET, "/api/sellers/account/42",
                Map.of(), null, StandardCharsets.UTF_8, null);
        Response notFound = Response.builder().status(404).request(request).build();
        when(sellerFacade.detailByAccountId(42L)).thenThrow(FeignException.errorStatus("SellerFacade#detailByAccountId", notFound));
        UserProxy userProxy = new UserProxy(sellerFacade);

        // Act
        var seller = userProxy.findSellerByAccountId(42L);

        // Assert
        assertNull(seller);
    }
}
