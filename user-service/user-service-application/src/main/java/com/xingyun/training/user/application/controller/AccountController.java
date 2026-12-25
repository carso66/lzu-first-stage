package com.xingyun.training.user.application.controller;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.common.domain.constants.UserApiConstants;

import com.xingyun.training.user.common.domain.constants.PageConstants;

import com.xingyun.training.user.application.converter.AccountRequestConverter;
import com.xingyun.training.user.application.converter.AccountVOConverter;
import com.xingyun.training.user.application.domain.request.account.ChangePasswordRequestVO;
import com.xingyun.training.user.application.domain.request.account.CreateAccountRequestVO;
import com.xingyun.training.user.application.domain.request.account.LoginRequestVO;
import com.xingyun.training.user.application.domain.request.account.SmsCodeRequestVO;
import com.xingyun.training.user.application.domain.request.account.UpdateStatusRequestVO;
import com.xingyun.training.user.application.domain.response.account.AccountResponseVO;
import com.xingyun.training.user.application.domain.response.account.LoginResponseVO;
import com.xingyun.training.user.application.domain.response.account.SmsCodeResponseVO;
import com.xingyun.training.user.client.domain.response.account.AccountResponse;
import com.xingyun.training.user.client.domain.response.account.LoginResponse;
import com.xingyun.training.user.client.facade.AccountFacade;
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
 * <p> @description 账号 HTTP 控制器：只处理 VO <-> Request/Response 转换和调用 Facade。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Tag(name = "账号接口", description = "账号创建、登录、详情、分页、启停、改密及短信验证码")
@RestController
@RequestMapping(UserApiConstants.ACCOUNT_BASE)
public class AccountController {

    private final AccountFacade accountFacade;

    /** 注入账号对外门面。 */
    public AccountController(AccountFacade accountFacade) {
        this.accountFacade = accountFacade;
    }

    /** 创建账号和对应的角色档案。 */
    @Operation(summary = "创建账号",
            description = "需携带 Bearer Token，同时创建账号与角色档案。角色为 SELLER 时必须提供店铺名称。")
    @PostMapping(UserApiConstants.PATH_CREATE)
    public ApiResponse<AccountResponseVO> create(@Valid @RequestBody CreateAccountRequestVO vo) {
        ApiResponse<AccountResponse> response = accountFacade.create(AccountRequestConverter.INSTANCE.toRequest(vo));
        return ResponseUtil.success(AccountVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 密码登录。 */
    @Operation(summary = "密码登录（免鉴权）",
            description = "校验账号密码并签发 JWT Token；复制 data.token 点击右上角 Authorize 填入即可调试受保护接口")
    @SecurityRequirements
    @PostMapping(UserApiConstants.PATH_LOGIN)
    public ApiResponse<LoginResponseVO> login(@Valid @RequestBody LoginRequestVO vo) {
        ApiResponse<LoginResponse> response = accountFacade.login(AccountRequestConverter.INSTANCE.toRequest(vo));
        return ResponseUtil.success(AccountVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 按 id 查询详情。 */
    @Operation(summary = "查询账号详情", description = "需携带 Bearer Token，按账号 ID 查询详情（手机号已脱敏）")
    @GetMapping(UserApiConstants.PATH_ACCOUNT_DETAIL)
    public ApiResponse<AccountResponseVO> detail(
            @Parameter(description = "账号 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_ACCOUNT_ID) Long accountId) {
        return ResponseUtil.success(AccountVOConverter.INSTANCE.toVO(accountFacade.detail(accountId).getData()));
    }

    /** 分页查询账号。 */
    @Operation(summary = "分页查询账号", description = "需携带 Bearer Token，按关键字与状态分页查询账号")
    @GetMapping(UserApiConstants.PATH_PAGE)
    public ApiResponse<PageResult<AccountResponseVO>> page(
            @Parameter(description = "页码（从 1 开始）", example = "1")
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @Parameter(description = "搜索关键字（账号/名称）")
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @Parameter(description = "状态（1 启用 / 0 禁用）")
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) Integer status) {
        return toVOPage(accountFacade.page(page, size, keyword, status));
    }

    /** 启停。 */
    @Operation(summary = "启停账号", description = "需携带 Bearer Token，启用或禁用指定账号")
    @PutMapping(UserApiConstants.PATH_ACCOUNT_STATUS)
    public ApiResponse<Void> updateStatus(
            @Parameter(description = "账号 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_ACCOUNT_ID) Long accountId,
            @Valid @RequestBody UpdateStatusRequestVO vo) {
        return accountFacade.updateStatus(accountId, AccountRequestConverter.INSTANCE.toRequest(vo));
    }

    /** 修改密码。 */
    @Operation(summary = "修改密码", description = "需携带 Bearer Token，校验原密码后更新为新密码")
    @PutMapping(UserApiConstants.PATH_ACCOUNT_PASSWORD)
    public ApiResponse<Void> changePassword(
            @Parameter(description = "账号 ID", example = "1")
            @PathVariable(UserApiConstants.VAR_ACCOUNT_ID) Long accountId,
            @Valid @RequestBody ChangePasswordRequestVO vo) {
        return accountFacade.changePassword(accountId, AccountRequestConverter.INSTANCE.toRequest(vo));
    }

    /** 发送短信验证码。 */
    @Operation(summary = "发送短信验证码（免鉴权）",
            description = "infrastructure-port 外部调用降级示例；mock 短信服务未启动时降级返回 123456")
    @SecurityRequirements
    @PostMapping(UserApiConstants.PATH_ACCOUNT_SMS_CODE)
    public ApiResponse<SmsCodeResponseVO> sendSmsCode(@Valid @RequestBody SmsCodeRequestVO vo) {
        return ResponseUtil.success(AccountVOConverter.INSTANCE.toVO(accountFacade.sendSmsCode(AccountRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /** Response 分页转 VO 分页。 */
    private ApiResponse<PageResult<AccountResponseVO>> toVOPage(ApiResponse<PageResult<AccountResponse>> response) {
        PageResult<AccountResponse> data = response.getData();
        List<AccountResponseVO> list = data.getList().stream().map(AccountVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(PageResult.of(list, data.getTotal(), data.getPage(), data.getSize()));
    }
}
