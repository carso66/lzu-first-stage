package com.xingyun.training.user.application.facade.query;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SellerQueryFacade {

    /** 按卖家 id 查询卖家详情。 */
    SellerResponse detail(Long sellerId);

    /** 按关联账号 ID 查询卖家详情。 */
    SellerResponse detailByAccountId(Long accountId);

    /** 分页查询卖家列表。 */
    PageResult<SellerResponse> page(int page, int size, String keyword, Integer status);
}
