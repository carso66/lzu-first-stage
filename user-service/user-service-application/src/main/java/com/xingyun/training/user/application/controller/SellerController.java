package com.xingyun.training.user.application.controller;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.application.converter.SellerRequestConverter;
import com.xingyun.training.user.application.converter.SellerVOConverter;
import com.xingyun.training.user.application.domain.request.seller.RegisterSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerRequestVO;
import com.xingyun.training.user.application.domain.request.seller.UpdateSellerStatusRequestVO;
import com.xingyun.training.user.application.domain.response.seller.SellerResponseVO;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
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
 * <p> @description 卖家 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Tag(name = "卖家接口", description = "卖家注册、详情、分页、资料修改与启停（W1 作业待补全实现）")
@RestController
@RequestMapping(UserApiConstants.SELLER_BASE)
public class SellerController {

    private final SellerFacade sellerFacade;

    public SellerController(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 注册。 */
    @Operation(summary = "注册卖家（免鉴权）",
            description = "同事务创建 SELLER 角色账号与卖家档案；重复账号或手机号返回 409（W1 作业待补全实现）")
    @SecurityRequirements
    @PostMapping(UserApiConstants.PATH_REGISTER)
    public ApiResponse<SellerResponseVO> register(@Valid @RequestBody RegisterSellerRequestVO vo) {
        return ResponseUtil.success(SellerVOConverter.INSTANCE.toVO(sellerFacade.register(SellerRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /** 按 id 查询详情。 */
    @Operation(summary = "查询卖家详情", description = "需携带 Bearer Token，按卖家 ID 查询详情（W1 作业待补全实现）")
    @GetMapping(UserApiConstants.PATH_SELLER_DETAIL)
    public ApiResponse<SellerResponseVO> detail(
            @Parameter(description = "卖家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_SELLER_ID) Long sellerId) {
        return ResponseUtil.success(SellerVOConverter.INSTANCE.toVO(sellerFacade.detail(sellerId).getData()));
    }

    /** 按登录账号 ID 查询卖家详情。 */
    @Operation(summary = "按账号查询卖家详情", description = "需携带 Bearer Token，按关联账号 ID 查询卖家详情")
    @GetMapping(UserApiConstants.PATH_SELLER_BY_ACCOUNT_ID)
    public ApiResponse<SellerResponseVO> detailByAccountId(
            @Parameter(description = "关联账号 ID", example = "2")
            @PathVariable("accountId") Long accountId) {
        return ResponseUtil.success(SellerVOConverter.INSTANCE.toVO(sellerFacade.detailByAccountId(accountId).getData()));
    }

    /** 分页查询卖家。 */
    @Operation(summary = "分页查询卖家", description = "需携带 Bearer Token，按关键字与状态分页查询卖家（W1 作业待补全实现）")
    @GetMapping(UserApiConstants.PATH_PAGE)
    public ApiResponse<PageResult<SellerResponseVO>> page(
            @Parameter(description = "页码（从 1 开始）", example = "1")
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @Parameter(description = "搜索关键字（姓名/手机号/店铺名）")
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @Parameter(description = "状态（1 启用 / 0 禁用）")
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) Integer status) {
        return toVOPage(sellerFacade.page(page, size, keyword, status));
    }

    /** 修改资料。 */
    @Operation(summary = "修改卖家资料", description = "需携带 Bearer Token，按变更字段局部更新卖家资料（W1 作业待补全实现）")
    @PutMapping(UserApiConstants.PATH_SELLER_DETAIL)
    public ApiResponse<SellerResponseVO> update(
            @Parameter(description = "卖家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_SELLER_ID) Long sellerId,
            @Valid @RequestBody UpdateSellerRequestVO vo) {
        return ResponseUtil.success(SellerVOConverter.INSTANCE.toVO(sellerFacade.update(sellerId, SellerRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /** 启停。 */
    @Operation(summary = "启停卖家", description = "需携带 Bearer Token，启用或禁用指定卖家（W1 作业待补全实现）")
    @PutMapping(UserApiConstants.PATH_SELLER_STATUS)
    public ApiResponse<Void> updateStatus(
            @Parameter(description = "卖家 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_SELLER_ID) Long sellerId,
            @Valid @RequestBody UpdateSellerStatusRequestVO vo) {
        return sellerFacade.updateStatus(sellerId, SellerRequestConverter.INSTANCE.toRequest(vo));
    }

    private ApiResponse<PageResult<SellerResponseVO>> toVOPage(ApiResponse<PageResult<SellerResponse>> response) {
        PageResult<SellerResponse> data = response.getData();
        List<SellerResponseVO> list = data.getList().stream().map(SellerVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(PageResult.of(list, data.getTotal(), data.getPage(), data.getSize()));
    }
}
