package com.xingyun.training.user.application.facade.impl.buyer;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.application.facade.cmd.BuyerCmdFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.client.facade.BuyerFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 买家 Facade 实现：只做编排，HTTP 入口在 BuyerController。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Service
public class BuyerFacadeImpl implements BuyerFacade {

    private final BuyerCmdFacade buyerCmdFacade;
    private final BuyerQueryFacade buyerQueryFacade;

    public BuyerFacadeImpl(BuyerCmdFacade buyerCmdFacade, BuyerQueryFacade buyerQueryFacade) {
        this.buyerCmdFacade = buyerCmdFacade;
        this.buyerQueryFacade = buyerQueryFacade;
    }

    /** 注册。 */
    @Override
    public ApiResponse<BuyerResponse> register(RegisterBuyerRequest request) {
        return ResponseUtil.success(buyerCmdFacade.register(request));
    }

    /** 查询详情。 */
    @Override
    public ApiResponse<BuyerResponse> detail(Long buyerId) {
        return ResponseUtil.success(buyerQueryFacade.detail(buyerId));
    }

    /** 分页查询。 */
    @Override
    public ApiResponse<PageResult<BuyerResponse>> page(int page, int size, String keyword, Integer status) {
        return ResponseUtil.success(buyerQueryFacade.page(page, size, keyword, status));
    }

    /** 修改资料。 */
    @Override
    public ApiResponse<BuyerResponse> update(Long buyerId, UpdateBuyerRequest request) {
        return ResponseUtil.success(buyerCmdFacade.update(buyerId, request));
    }

    /** 修改状态。 */
    @Override
    public ApiResponse<Void> updateStatus(Long buyerId, UpdateStatusRequest request) {
        buyerCmdFacade.updateStatus(buyerId, request.getStatus());
        return ResponseUtil.success();
    }

    /** 查询当前有效买家；空身份等规则交给 Query 层处理。 */
    @Override
    public ApiResponse<BuyerResponse> current() {
        return ResponseUtil.success(buyerQueryFacade.current());
    }
}
