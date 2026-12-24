package com.xingyun.training.user.application.controller;

import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前买家内部 HTTP 入口：只路由至买家对外 Facade，不读取仓储或自行判断角色。
 * /internal/** 由现有 TokenInterceptor 保护，身份只取请求 Token，不接受查询参数指定买家。
 */
@RestController
@Tag(name = "买家内部接口", description = "为支付域提供当前有效买家的身份信息")
public class InternalBuyerController {

    /** 复用已实现的薄门面，不越层调用 Query 或领域服务。 */
    private final BuyerFacade buyerFacade;

    /** 使用构造器注入，保持依赖显式且便于测试隔离。 */
    public InternalBuyerController(BuyerFacade buyerFacade) {
        this.buyerFacade = buyerFacade;
    }

    /** 无身份编号入参；响应沿用 BuyerResponse，支付域只消费其中的买家身份字段。 */
    @GetMapping(UserApiConstants.BUYER_CURRENT)
    @Operation(summary = "查询当前有效买家",
            description = "需携带原 Bearer Token，不接受账号或买家编号作为身份来源。"
                    + "实时账号角色须为 BUYER，账号和买家档案均启用；"
                    + "未登录或 Token 无效返回 401，非有效买家返回 403。")
    public ApiResponse<BuyerResponse> current() {
        return ResponseUtil.success(buyerFacade.current().getData());
    }
}
