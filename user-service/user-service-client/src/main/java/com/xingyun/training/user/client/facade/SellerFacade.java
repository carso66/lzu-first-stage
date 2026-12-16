package com.xingyun.training.user.client.facade;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * <p> @description 卖家对外 Facade：HTTP/Feign 契约。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "user-service", contextId = "sellerFacade", url = "${app.user-service.url:}")
public interface SellerFacade {

    /** 注册。 */
    @PostMapping(UserApiConstants.SELLER_REGISTER)
    ApiResponse<SellerResponse> register(@RequestBody RegisterSellerRequest request);

    /** 查询详情。 */
    @GetMapping(UserApiConstants.SELLER_DETAIL)
    ApiResponse<SellerResponse> detail(@PathVariable("sellerId") Long sellerId);

    /** 按关联账号 ID 查询卖家详情，供跨服务校验卖家身份使用。 */
    @GetMapping(UserApiConstants.SELLER_BY_ACCOUNT_ID)
    ApiResponse<SellerResponse> detailByAccountId(@PathVariable("accountId") Long accountId);

    /** 分页查询。 */
    @GetMapping(UserApiConstants.SELLER_PAGE)
    ApiResponse<PageResult<SellerResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) Integer status);

    /** 修改资料。 */
    @PutMapping(UserApiConstants.SELLER_DETAIL)
    ApiResponse<SellerResponse> update(@PathVariable("sellerId") Long sellerId,
                                       @RequestBody UpdateSellerRequest request);

    /** 修改状态。 */
    @PutMapping(UserApiConstants.SELLER_STATUS)
    ApiResponse<Void> updateStatus(@PathVariable("sellerId") Long sellerId,
                                   @RequestBody UpdateStatusRequest request);
}
