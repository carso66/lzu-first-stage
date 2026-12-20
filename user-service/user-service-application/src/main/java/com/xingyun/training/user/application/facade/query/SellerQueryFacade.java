package com.xingyun.training.user.application.facade.query;

import com.xingyun.training.user.client.domain.response.seller.SellerResponse;
import com.xingyun.training.user.client.domain.response.seller.CurrentSellerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SellerQueryFacade {

    /** 从已验证登录上下文取账号，实时校验账号与卖家档案后返回最小身份。 */
    CurrentSellerResponse current();

    /** 按卖家 id 查询卖家详情。 */
    SellerResponse detail(Long sellerId);

    /** 分页查询卖家列表。 */
    PageResult<SellerResponse> page(int page, int size, String keyword, Integer status);
}
