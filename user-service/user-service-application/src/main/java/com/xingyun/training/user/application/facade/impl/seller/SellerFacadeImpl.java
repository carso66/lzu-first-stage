package com.xingyun.training.user.application.facade.impl.seller;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.application.facade.cmd.SellerCmdFacade;
import com.xingyun.training.user.application.facade.query.SellerQueryFacade;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.request.seller.RegisterSellerRequest;
import com.xingyun.training.user.client.domain.request.seller.UpdateSellerRequest;
import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.client.facade.SellerFacade;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 卖家 Facade 实现：只做编排，HTTP 入口在 SellerController。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Service
public class SellerFacadeImpl implements SellerFacade {

    private final SellerCmdFacade sellerCmdFacade;
    private final SellerQueryFacade sellerQueryFacade;

    public SellerFacadeImpl(SellerCmdFacade sellerCmdFacade, SellerQueryFacade sellerQueryFacade) {
        this.sellerCmdFacade = sellerCmdFacade;
        this.sellerQueryFacade = sellerQueryFacade;
    }

    /** 只转发当前有效卖家查询并统一包装，不在这里重复身份校验或访问仓储。 */
    @Override
    public ApiResponse<CurrentSellerResponse> current() {
        return ResponseUtil.success(sellerQueryFacade.current());
    }

    /** 注册。 */
    @Override
    public ApiResponse<SellerResponse> register(RegisterSellerRequest request) {
        return ResponseUtil.success(sellerCmdFacade.register(request));
    }

    /** 查询详情。 */
    @Override
    public ApiResponse<SellerResponse> detail(Long sellerId) {
        return ResponseUtil.success(sellerQueryFacade.detail(sellerId));
    }

    /** 分页查询。 */
    @Override
    public ApiResponse<PageResult<SellerResponse>> page(int page, int size, String keyword, Integer status) {
        return ResponseUtil.success(sellerQueryFacade.page(page, size, keyword, status));
    }

    /** 修改资料。 */
    @Override
    public ApiResponse<SellerResponse> update(Long sellerId, UpdateSellerRequest request) {
        return ResponseUtil.success(sellerCmdFacade.update(sellerId, request));
    }

    /** 修改状态。 */
    @Override
    public ApiResponse<Void> updateStatus(Long sellerId, UpdateStatusRequest request) {
        sellerCmdFacade.updateStatus(sellerId, request.getStatus());
        return ResponseUtil.success();
    }
}
