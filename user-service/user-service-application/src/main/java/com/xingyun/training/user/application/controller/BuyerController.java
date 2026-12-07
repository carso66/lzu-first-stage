package com.xingyun.training.user.application.controller;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.application.converter.BuyerRequestConverter;
import com.xingyun.training.user.application.converter.BuyerVOConverter;
import com.xingyun.training.user.application.domain.request.buyer.RegisterBuyerRequestVO;
import com.xingyun.training.user.application.domain.request.buyer.UpdateBuyerRequestVO;
import com.xingyun.training.user.application.domain.request.buyer.UpdateBuyerStatusRequestVO;
import com.xingyun.training.user.application.domain.response.buyer.BuyerResponseVO;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 买家 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Tag(name = "买家接口", description = "买家注册、详情、分页、资料修改与启停")
@RestController
@RequestMapping(UserApiConstants.BUYER_BASE)
public class BuyerController {

    private final BuyerFacade buyerFacade;

    public BuyerController(BuyerFacade buyerFacade) {
        this.buyerFacade = buyerFacade;
    }

    /** 注册。 */
    @Operation(summary = "注册买家（免鉴权）",
            description = "同事务创建 BUYER 角色账号与买家档案；重复账号或手机号返回 409")
    @SecurityRequirements
    @PostMapping(UserApiConstants.PATH_REGISTER)
    public ApiResponse<BuyerResponseVO> register(@Valid @RequestBody RegisterBuyerRequestVO vo) {
        return ResponseUtil.success(BuyerVOConverter.INSTANCE.toVO(buyerFacade.register(BuyerRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /** 按 id 查询详情。 */
    @Operation(summary = "查询买家详情", description = "需携带 Bearer Token，按买家 ID 查询详情（手机号已脱敏）")
    @GetMapping(UserApiConstants.PATH_BUYER_DETAIL)
    public ApiResponse<BuyerResponseVO> detail(
            @Parameter(description = "买家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_BUYER_ID) Long buyerId) {
        return ResponseUtil.success(BuyerVOConverter.INSTANCE.toVO(buyerFacade.detail(buyerId).getData()));
    }

    /** 分页查询买家。 */
    @Operation(summary = "分页查询买家", description = "需携带 Bearer Token，按关键字与状态分页查询买家（W1 作业待补全实现）")
    @GetMapping(UserApiConstants.PATH_PAGE)
    public ApiResponse<PageResult<BuyerResponseVO>> page(
            @Parameter(description = "页码（从 1 开始）", example = "1")
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @Parameter(description = "搜索关键字（姓名/手机号）")
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @Parameter(description = "状态（1 启用 / 0 禁用）")
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) Integer status) {
        return toVOPage(buyerFacade.page(page, size, keyword, status));
    }

    /** 修改资料。 */
    @Operation(summary = "修改买家资料", description = "需携带 Bearer Token，按变更字段局部更新买家资料")
    @PutMapping(UserApiConstants.PATH_BUYER_DETAIL)
    public ApiResponse<BuyerResponseVO> update(
            @Parameter(description = "买家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_BUYER_ID) Long buyerId,
            @Valid @RequestBody UpdateBuyerRequestVO vo) {
        return ResponseUtil.success(BuyerVOConverter.INSTANCE.toVO(buyerFacade.update(buyerId, BuyerRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /** 启停。 */
    @Operation(summary = "启停买家", description = "需携带 Bearer Token，启用或禁用指定买家")
    @PutMapping(UserApiConstants.PATH_BUYER_STATUS)
    public ApiResponse<Void> updateStatus(
            @Parameter(description = "买家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_BUYER_ID) Long buyerId,
            @Valid @RequestBody UpdateBuyerStatusRequestVO vo) {
        return buyerFacade.updateStatus(buyerId, BuyerRequestConverter.INSTANCE.toRequest(vo));
    }

    private ApiResponse<PageResult<BuyerResponseVO>> toVOPage(ApiResponse<PageResult<BuyerResponse>> response) {
        PageResult<BuyerResponse> data = response.getData();
        List<BuyerResponseVO> list = data.getList().stream().map(BuyerVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(PageResult.of(list, data.getTotal(), data.getPage(), data.getSize()));
    }
}
