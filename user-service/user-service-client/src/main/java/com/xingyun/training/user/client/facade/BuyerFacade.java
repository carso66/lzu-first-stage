package com.xingyun.training.user.client.facade;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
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
 * <p> @description 买家对外 Facade：HTTP/Feign 契约。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "user-service", contextId = "buyerFacade")
public interface BuyerFacade {

    /** 注册。 */
    @PostMapping(UserApiConstants.BUYER_REGISTER)
    ApiResponse<BuyerResponse> register(@RequestBody RegisterBuyerRequest request);

    /** 查询详情。 */
    @GetMapping(UserApiConstants.BUYER_DETAIL)
    ApiResponse<BuyerResponse> detail(@PathVariable("buyerId") Long buyerId);

    /** 分页查询。 */
    @GetMapping(UserApiConstants.BUYER_PAGE)
    ApiResponse<PageResult<BuyerResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) Integer status);

    /** 修改资料。 */
    @PutMapping(UserApiConstants.BUYER_DETAIL)
    ApiResponse<BuyerResponse> update(@PathVariable("buyerId") Long buyerId,
                                      @RequestBody UpdateBuyerRequest request);

    /** 修改状态。 */
    @PutMapping(UserApiConstants.BUYER_STATUS)
    ApiResponse<Void> updateStatus(@PathVariable("buyerId") Long buyerId,
                                   @RequestBody UpdateStatusRequest request);

    /**
     * 查询当前登录账号对应的有效买家。
     * 不带买家编号参数，身份只从请求的 Bearer Token 读取；支付域经此接口获取下单买家。
     */
    @GetMapping(UserApiConstants.BUYER_CURRENT)
    ApiResponse<BuyerResponse> current();
}
