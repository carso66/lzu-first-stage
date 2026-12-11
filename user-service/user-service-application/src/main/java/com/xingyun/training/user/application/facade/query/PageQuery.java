package com.xingyun.training.user.application.facade.query;

import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

/**
 * <p> @description 用户域分页条件校验。
 *
 * @author : 训练项目组
 * @date : 2026-12-10
 **/
public final class PageQuery {

    private PageQuery() {
    }

    /** 校验正数页码、页大小和可选的用户状态。 */
    public static void validate(int page, int size, Integer status) {
        if (page < 1 || size < 1) {
            throw new BizException(UserServiceErrorCode.PARAM_ERROR);
        }
        UserStatusEnum.from(status);
    }
}
