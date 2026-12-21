package com.xingyun.training.user.client.facade;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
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
@FeignClient(name = "user-service", contextId = "sellerFacade")
public interface SellerFacade {

    /**
     * 查询当前有效卖家，无账号/卖家编号入参；身份由已验证的登录上下文确定。
     * 调用方须透传原 Bearer Token；服务端对内部路径鉴权，并再次校验实时账号与卖家状态。
     */
    @GetMapping(UserApiConstants.SELLER_CURRENT)
    ApiResponse<CurrentSellerResponse> current();

    /** 注册。 */
    @PostMapping(UserApiConstants.SELLER_REGISTER)
    ApiResponse<SellerResponse> register(@RequestBody RegisterSellerRequest request);

    /** 查询详情。 */
    @GetMapping(UserApiConstants.SELLER_DETAIL)
    ApiResponse<SellerResponse> detail(@PathVariable("sellerId") Long sellerId);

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
