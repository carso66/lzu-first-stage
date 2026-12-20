package com.xingyun.training.user.application.controller;

import com.xingyun.training.user.application.converter.SellerVOConverter;
import com.xingyun.training.user.application.domain.response.seller.CurrentSellerResponseVO;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前卖家内部 HTTP 入口：只路由至对外 Facade 并转换 VO，不读取仓储或自行判断角色。
 * /internal/** 由现有 TokenInterceptor 保护，路径名称不代表额外的服务间身份隔离。
 */
@RestController
@Tag(name = "卖家内部接口", description = "为商品域提供当前有效卖家的最小可信身份")
public class InternalSellerController {

    /** 复用已实现的薄门面，不越层调用 Query 或领域服务。 */
    private final SellerFacade sellerFacade;

    /** 使用构造器注入，便于保持依赖显式和测试隔离。 */
    public InternalSellerController(SellerFacade sellerFacade) {
        this.sellerFacade = sellerFacade;
    }

    /** 无身份编号入参；客户端不能通过 query/body 指定其他账号或卖家。 */
    @GetMapping(UserApiConstants.SELLER_CURRENT)
    @Operation(summary = "查询当前有效卖家",
            description = "需携带原 Bearer Token，不接受账号或卖家编号作为身份来源。"
                    + "实时账号角色须为 SELLER，账号和卖家档案均启用；"
                    + "未登录或 Token 无效返回 401，非有效卖家返回 403。")
    public ApiResponse<CurrentSellerResponseVO> current() {
        return ResponseUtil.success(
                SellerVOConverter.INSTANCE.toCurrentVO(sellerFacade.current().getData()));
    }
}
